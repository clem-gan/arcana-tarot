package com.gyp.tarot.service;

import com.gyp.tarot.config.TarotAiGuardProperties;
import com.gyp.tarot.config.TarotAuthProperties;
import com.gyp.tarot.entity.AiUsageLogEntity;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.mapper.AiUsageLogMapper;
import com.gyp.tarot.security.AuthenticatedUser;
import io.agentscope.core.model.ChatUsage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * AI 解牌接口防刷、单次隐匿调用凭证校验、Token 统计与异常邮件告警服务。
 */
@Service
public class AiUsageGuardService {

    /**
     * 日志记录器。
     */
    private static final Logger log = LoggerFactory.getLogger(AiUsageGuardService.class);

    /**
     * Redis 原子读取并删除 Lua 脚本（兼容 Redis 6.0+）。
     */
    private static final DefaultRedisScript<String> GET_AND_DELETE_SCRIPT = new DefaultRedisScript<>(
            AiGuardConstant.GET_AND_DELETE_LUA,
            String.class
    );

    /**
     * AI 防护阈值配置属性。
     */
    private final TarotAiGuardProperties properties;

    /**
     * 认证存储类型配置属性。
     */
    private final TarotAuthProperties authProperties;

    /**
     * AI 调用审计日志 Mapper。
     */
    private final AiUsageLogMapper aiUsageLogMapper;

    /**
     * 邮件告警投递服务。
     */
    private final EmailService emailService;

    /**
     * Spring Redis 字符串模板提供器。
     */
    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;

    /**
     * 内存降级模式下的临时键值存储。
     */
    private final Map<String, ExpiringValue> localStore = new ConcurrentHashMap<>();

    /**
     * 内存降级模式下的滑动计数桶存储。
     */
    private final Map<String, ExpiringCounter> localCounters = new ConcurrentHashMap<>();

    /**
     * 累计触发告警邮件次数（便于监控与测试断言）。
     */
    private final AtomicLong alertCount = new AtomicLong(0);

    /**
     * 最近一次触发的告警类型。
     */
    private final AtomicReference<String> lastAlertType = new AtomicReference<>("");

    /**
     * 构造 AI 安全防护服务。
     *
     * @param properties            AI 防护配置
     * @param authProperties        认证配置
     * @param aiUsageLogMapper      AI 使用日志 Mapper
     * @param emailService          邮件投递服务
     * @param redisTemplateProvider Redis 模板提供器
     */
    public AiUsageGuardService(
            TarotAiGuardProperties properties,
            TarotAuthProperties authProperties,
            AiUsageLogMapper aiUsageLogMapper,
            EmailService emailService,
            ObjectProvider<StringRedisTemplate> redisTemplateProvider
    ) {
        this.properties = properties;
        this.authProperties = authProperties;
        this.aiUsageLogMapper = aiUsageLogMapper;
        this.emailService = emailService;
        this.redisTemplateProvider = redisTemplateProvider;
    }

    /**
     * 为已认证用户签发单次 AI 解牌/追问调用凭证（60 秒有效，使用即销毁）。
     *
     * @param userId   已认证用户 ID
     * @param clientIp 客户端 IP
     * @return 32 位一次性调用凭证
     */
    public String issueOracleTicket(Long userId, String clientIp) {
        if (properties.isEnabled() && userId != null) {
            String minBucket = LocalDateTime.now().format(DateTimeFormatter.ofPattern(AiGuardConstant.MIN_BUCKET_PATTERN));
            long ticketCount = incrementCounter(
                    AiGuardConstant.REDIS_TICKET_RATE_PREFIX + userId + ":" + minBucket,
                    1,
                    Duration.ofMinutes(2)
            );
            if (ticketCount > properties.getTicketCallsPerMinute()) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        AiGuardConstant.ERROR_TICKET_RATE_LIMITED.getValue()
                );
            }
        }
        String ticket = UUID.randomUUID().toString().replace("-", "");
        Duration ttl = Duration.ofSeconds(Math.max(properties.getTicketTtlSeconds(), 10));
        String payload = userId + AuthConstant.PAYLOAD_DELIM + (clientIp == null ? "" : clientIp);
        StringRedisTemplate redis = activeRedis();
        if (redis != null) {
            redis.opsForValue().set(AiGuardConstant.REDIS_TICKET_PREFIX + ticket, payload, ttl);
        } else {
            pruneLocalMapsIfNeeded();
            localStore.put(
                    AiGuardConstant.REDIS_TICKET_PREFIX + ticket,
                    new ExpiringValue(payload, System.currentTimeMillis() + ttl.toMillis())
            );
        }
        return ticket;
    }

    /**
     * 校验并原子销毁单次调用凭证；当 {@code requireTicket=true} 且凭证无效时记录拦截日志并返回 403。
     *
     * @param user     当前认证用户
     * @param ticket   请求头携带的一次性凭证
     * @param clientIp 客户端 IP
     * @param endpoint 目标接口路径
     */
    public void verifyAndConsumeTicket(AuthenticatedUser user, String ticket, String clientIp, String endpoint) {
        if (!properties.isEnabled() || !properties.isRequireTicket()) {
            return;
        }
        if (ticket == null || ticket.isBlank()) {
            recordBlocked(user, clientIp, endpoint, AiGuardConstant.BLOCK_MISSING_TICKET);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, AiGuardConstant.ERROR_INVALID_TICKET.getValue());
        }
        String trimmed = ticket.trim();
        String key = AiGuardConstant.REDIS_TICKET_PREFIX + trimmed;
        String stored;
        StringRedisTemplate redis = activeRedis();
        if (redis != null) {
            stored = redis.execute(GET_AND_DELETE_SCRIPT, List.of(key));
        } else {
            ExpiringValue entry = localStore.remove(key);
            stored = (entry != null && entry.expiresAt() >= System.currentTimeMillis()) ? entry.value() : null;
        }
        String expectedPrefix = user.userId() + AuthConstant.PAYLOAD_DELIM;
        if (stored == null || !stored.startsWith(expectedPrefix)) {
            recordBlocked(user, clientIp, endpoint, AiGuardConstant.BLOCK_INVALID_OR_REUSED_TICKET);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, AiGuardConstant.ERROR_INVALID_TICKET.getValue());
        }
    }

    /**
     * 执行用户级与全局级调用频控；超出阈值时记录拦截日志、触发高频邮件告警并抛出 HTTP 429。
     *
     * @param user     当前认证用户
     * @param clientIp 客户端 IP
     * @param endpoint 目标接口路径
     */
    public void checkRateLimit(AuthenticatedUser user, String clientIp, String endpoint) {
        if (!properties.isEnabled() || user == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        String minBucket = now.format(DateTimeFormatter.ofPattern(AiGuardConstant.MIN_BUCKET_PATTERN));
        String hourBucket = now.format(DateTimeFormatter.ofPattern(AiGuardConstant.HOUR_BUCKET_PATTERN));

        long userMin = incrementCounter(
                AiGuardConstant.REDIS_RATE_PREFIX + "umin:" + user.userId() + ":" + minBucket, 1, Duration.ofMinutes(2));
        long userHour = incrementCounter(
                AiGuardConstant.REDIS_RATE_PREFIX + "uhour:" + user.userId() + ":" + hourBucket, 1, Duration.ofHours(2));
        long globalMin = incrementCounter(
                AiGuardConstant.REDIS_RATE_PREFIX + "gmin:" + minBucket, 1, Duration.ofMinutes(2));

        if (globalMin >= properties.getAlertCallsPerMinute()) {
            triggerAlertAsync(
                    AiGuardConstant.ALERT_TYPE_HIGH_FREQUENCY,
                    AiGuardConstant.ALERT_TITLE_GLOBAL_FREQ.getValue(),
                    buildAlertDetails(AiGuardConstant.ALERT_REASON_GLOBAL_MIN_SPIKE, user, clientIp, endpoint,
                            AiGuardConstant.DETAIL_GLOBAL_MIN_CALLS, String.valueOf(globalMin),
                            AiGuardConstant.DETAIL_USER_MIN_CALLS, String.valueOf(userMin),
                            AiGuardConstant.DETAIL_DAILY_TOKENS, String.valueOf(getTodayTokens()))
            );
        }

        String blockReason = null;
        if (userMin > properties.getUserCallsPerMinute()) {
            blockReason = AiGuardConstant.BLOCK_USER_MIN_LIMIT.formatted(userMin, properties.getUserCallsPerMinute());
        } else if (userHour > properties.getUserCallsPerHour()) {
            blockReason = AiGuardConstant.BLOCK_USER_HOUR_LIMIT.formatted(userHour, properties.getUserCallsPerHour());
        } else if (globalMin > properties.getGlobalCallsPerMinute()) {
            blockReason = AiGuardConstant.BLOCK_GLOBAL_MIN_LIMIT.formatted(globalMin, properties.getGlobalCallsPerMinute());
        }

        if (blockReason != null) {
            recordBlocked(user, clientIp, endpoint, blockReason);
            triggerAlertAsync(
                    AiGuardConstant.ALERT_TYPE_HIGH_FREQUENCY,
                    AiGuardConstant.ALERT_TITLE_RATE_BLOCKED.getValue(),
                    buildAlertDetails(blockReason, user, clientIp, endpoint,
                            AiGuardConstant.DETAIL_GLOBAL_MIN_CALLS, String.valueOf(globalMin),
                            AiGuardConstant.DETAIL_USER_MIN_CALLS, String.valueOf(userMin),
                            AiGuardConstant.DETAIL_USER_HOUR_CALLS, String.valueOf(userHour))
            );
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, AiGuardConstant.ERROR_RATE_LIMITED.getValue());
        }
    }

    /**
     * 估算并落库本次 AI 调用的 Token 消耗（无大模型原始用量数据时按文本长度估算）。
     *
     * @param user       当前认证用户
     * @param clientIp   客户端 IP
     * @param endpoint   目标接口路径
     * @param promptText 发送给大模型的提示词文本
     * @param replyText  大模型返回的响应文本
     * @param durationMs 调用耗时（毫秒）
     */
    public void recordUsage(
            AuthenticatedUser user,
            String clientIp,
            String endpoint,
            String promptText,
            String replyText,
            long durationMs
    ) {
        recordUsage(user, clientIp, endpoint, null, promptText, replyText, durationMs);
    }

    /**
     * 记录并落库本次 AI 调用的 Token 消耗：优先使用大模型 API 返回的真实 {@link ChatUsage}，
     * 仅在模型未回传用量时回退到本地估算；若单次/10 分钟/单日消耗超过阈值则发送邮件告警。
     *
     * @param user       当前认证用户
     * @param clientIp   客户端 IP
     * @param endpoint   目标接口路径
     * @param llmUsage   大模型响应附带的真实 Token 用量（可为 {@code null}）
     * @param promptText 发送给大模型的提示词文本（回退估算使用）
     * @param replyText  大模型返回的响应文本（回退估算使用）
     * @param durationMs 调用耗时（毫秒）
     */
    public void recordUsage(
            AuthenticatedUser user,
            String clientIp,
            String endpoint,
            ChatUsage llmUsage,
            String promptText,
            String replyText,
            long durationMs
    ) {
        boolean hasRealUsage = llmUsage != null && (llmUsage.getInputTokens() > 0 || llmUsage.getOutputTokens() > 0);
        int promptTokens = hasRealUsage ? Math.max(llmUsage.getInputTokens(), 0) : estimateTokens(promptText);
        int completionTokens = hasRealUsage ? Math.max(llmUsage.getOutputTokens(), 0) : estimateTokens(replyText);
        int totalTokens = promptTokens + completionTokens;

        AiUsageLogEntity entity = new AiUsageLogEntity();
        entity.setUserId(user != null ? user.userId() : null);
        entity.setUsername(user != null ? user.username() : AiGuardConstant.USER_GUEST);
        entity.setIpAddress(abbreviate(clientIp, AuthConstant.PASSWORD_MAX_LEN));
        entity.setEndpoint(abbreviate(endpoint, AuthConstant.EMAIL_MAX_LEN));
        entity.setPromptTokens(promptTokens);
        entity.setCompletionTokens(completionTokens);
        entity.setTotalTokens(totalTokens);
        entity.setDurationMs(Math.max(durationMs, 0L));
        entity.setBlocked(false);
        aiUsageLogMapper.insert(entity);

        if (!properties.isEnabled()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        String tenMinSlot = now.format(DateTimeFormatter.ofPattern(AiGuardConstant.HOUR_BUCKET_PATTERN))
                + "_" + (now.getMinute() / 10);
        String daySlot = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);

        long tenMinTokens = incrementCounter(
                AiGuardConstant.REDIS_TOKEN_PREFIX + "10m:" + tenMinSlot, totalTokens, Duration.ofMinutes(15));
        long dailyTokens = incrementCounter(
                AiGuardConstant.REDIS_TOKEN_PREFIX + "day:" + daySlot, totalTokens, Duration.ofHours(36));

        String spikeReason = null;
        if (totalTokens >= properties.getAlertSingleCallTokens()) {
            spikeReason = AiGuardConstant.ALERT_REASON_SINGLE_TOKENS.formatted(totalTokens);
        } else if (tenMinTokens >= properties.getAlertTokensPer10Min()) {
            spikeReason = AiGuardConstant.ALERT_REASON_10M_TOKENS.formatted(tenMinTokens);
        } else if (dailyTokens >= properties.getAlertDailyTokens()) {
            spikeReason = AiGuardConstant.ALERT_REASON_DAILY_TOKENS.formatted(dailyTokens);
        }

        if (spikeReason != null) {
            triggerAlertAsync(
                    AiGuardConstant.ALERT_TYPE_TOKEN_SPIKE,
                    AiGuardConstant.ALERT_TITLE_TOKEN_SPIKE.getValue(),
                    buildAlertDetails(spikeReason, user, clientIp, endpoint,
                            AiGuardConstant.DETAIL_CALL_TOKENS,
                            AiGuardConstant.DETAIL_CALL_TOKENS_FORMAT.formatted(totalTokens, promptTokens, completionTokens),
                            AiGuardConstant.DETAIL_10M_TOKENS, String.valueOf(tenMinTokens),
                            AiGuardConstant.DETAIL_TODAY_TOKENS, String.valueOf(dailyTokens))
            );
        }
    }

    /**
     * 估算中英混排文本的大致 Token 数量。
     *
     * @param text 待估算文本
     * @return 估算 Token 数
     */
    public int estimateTokens(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        int cjkCount = 0;
        int otherChars = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.UnicodeScript.of(ch) == Character.UnicodeScript.HAN) {
                cjkCount++;
            } else if (!Character.isWhitespace(ch)) {
                otherChars++;
            }
        }
        return Math.max(1, (int) Math.ceil(cjkCount * 1.5 + otherChars * 0.35));
    }

    /**
     * 获取自服务启动以来触发的告警累计次数。
     *
     * @return 告警累计次数
     */
    public long getAlertCount() {
        return alertCount.get();
    }

    /**
     * 获取最近一次触发的告警类型标识。
     *
     * @return 告警类型名称
     */
    public String getLastAlertType() {
        return lastAlertType.get();
    }

    /**
     * 清空内存测试环境下的计数器与告警状态。
     */
    public void resetInMemoryCountersForTest() {
        localStore.clear();
        localCounters.clear();
        alertCount.set(0);
        lastAlertType.set("");
    }

    /**
     * 将被安全规则拦截的请求写入 {@code ai_usage_logs} 审计表。
     *
     * @param user     触发用户
     * @param clientIp 来源 IP
     * @param endpoint 目标接口
     * @param reason   拦截原因
     */
    private void recordBlocked(AuthenticatedUser user, String clientIp, String endpoint, String reason) {
        try {
            AiUsageLogEntity entity = new AiUsageLogEntity();
            entity.setUserId(user != null ? user.userId() : null);
            entity.setUsername(user != null ? user.username() : AiGuardConstant.USER_ANONYMOUS);
            entity.setIpAddress(abbreviate(clientIp, AuthConstant.PASSWORD_MAX_LEN));
            entity.setEndpoint(abbreviate(endpoint, AuthConstant.EMAIL_MAX_LEN));
            entity.setPromptTokens(0);
            entity.setCompletionTokens(0);
            entity.setTotalTokens(0);
            entity.setDurationMs(0L);
            entity.setBlocked(true);
            entity.setBlockReason(abbreviate(reason, 255));
            aiUsageLogMapper.insert(entity);
        } catch (Exception ex) {
            log.warn("写入 AI 拦截日志失败: {}", ex.getMessage());
        }
    }

    /**
     * 在满足冷却时间条件时异步触发管理员安全告警邮件。
     *
     * @param alertType 告警类型
     * @param title     告警标题
     * @param details   告警详情指标表
     */
    private void triggerAlertAsync(String alertType, String title, Map<String, String> details) {
        if (!acquireAlertCooldown(alertType)) {
            return;
        }
        alertCount.incrementAndGet();
        lastAlertType.set(alertType);
        String targetEmail = properties.getAlertEmail();
        CompletableFuture.runAsync(() -> {
            try {
                emailService.sendAiAlertEmail(targetEmail, alertType, title, details);
            } catch (Exception ex) {
                log.error("异步发送 AI 告警邮件失败: {}", ex.getMessage(), ex);
            }
        });
    }

    /**
     * 按告警类型抢占发送冷却锁，防止短时间内重复轰炸管理员邮箱。
     *
     * @param alertType 告警类型
     * @return {@code true} 表示允许本次发送
     */
    private boolean acquireAlertCooldown(String alertType) {
        Duration cooldown = Duration.ofMinutes(Math.max(properties.getAlertCooldownMinutes(), 1));
        String key = AiGuardConstant.REDIS_ALERT_COOL_PREFIX + alertType;
        StringRedisTemplate redis = activeRedis();
        if (redis != null) {
            Boolean acquired = redis.opsForValue().setIfAbsent(key, AuthConstant.FLAG_ONE, cooldown);
            return Boolean.TRUE.equals(acquired);
        }
        long now = System.currentTimeMillis();
        ExpiringValue prev = localStore.get(key);
        if (prev != null && prev.expiresAt() > now) {
            return false;
        }
        localStore.put(key, new ExpiringValue(AuthConstant.FLAG_ONE, now + cooldown.toMillis()));
        return true;
    }

    /**
     * 原子递增指定时间桶内的调用次数或 Token 累计值。
     *
     * @param key   计数器键
     * @param delta 本次增量
     * @param ttl   时间桶过期时长
     * @return 递增后的当前累计值
     */
    private long incrementCounter(String key, long delta, Duration ttl) {
        StringRedisTemplate redis = activeRedis();
        if (redis != null) {
            Long val = redis.opsForValue().increment(key, delta);
            if (val != null && val == delta) {
                redis.expire(key, ttl);
            }
            return val != null ? val : delta;
        }
        long now = System.currentTimeMillis();
        pruneLocalMapsIfNeeded();
        ExpiringCounter counter = localCounters.compute(key, (k, existing) -> {
            if (existing == null || existing.expiresAt() <= now) {
                ExpiringCounter fresh = new ExpiringCounter(now + ttl.toMillis());
                fresh.value().addAndGet(delta);
                return fresh;
            }
            existing.value().addAndGet(delta);
            return existing;
        });
        return counter.value().get();
    }

    /**
     * 查询当日全站已累计消耗的 Token 数量。
     *
     * @return 当日累计 Token 数
     */
    private long getTodayTokens() {
        String key = AiGuardConstant.REDIS_TOKEN_PREFIX + "day:"
                + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        StringRedisTemplate redis = activeRedis();
        if (redis != null) {
            String raw = redis.opsForValue().get(key);
            if (raw != null) {
                try {
                    return Long.parseLong(raw);
                } catch (NumberFormatException ignored) {
                    return 0L;
                }
            }
            return 0L;
        }
        ExpiringCounter counter = localCounters.get(key);
        return (counter != null && counter.expiresAt() > System.currentTimeMillis()) ? counter.value().get() : 0L;
    }

    /**
     * 当认证存储模式为 Redis 时返回可用的 {@link StringRedisTemplate}。
     *
     * @return Redis 模板或 {@code null}
     */
    private StringRedisTemplate activeRedis() {
        if (!AuthConstant.STORE_TYPE_REDIS.equalsIgnoreCase(authProperties.getStoreType())) {
            return null;
        }
        return redisTemplateProvider.getIfAvailable();
    }

    /**
     * 组装安全告警邮件明细表。
     *
     * @param reason   触发原因描述
     * @param user     触发用户
     * @param clientIp 来源 IP
     * @param endpoint 目标接口路径
     * @param k1       指标键 1
     * @param v1       指标值 1
     * @param k2       指标键 2
     * @param v2       指标值 2
     * @param k3       指标键 3
     * @param v3       指标值 3
     * @return 有序告警指标键值对
     */
    private Map<String, String> buildAlertDetails(
            String reason,
            AuthenticatedUser user,
            String clientIp,
            String endpoint,
            String k1, String v1,
            String k2, String v2,
            String k3, String v3
    ) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put(AiGuardConstant.DETAIL_REASON, reason);
        map.put(AiGuardConstant.DETAIL_USER,
                user != null ? user.username() + " (ID=" + user.userId() + ")" : AiGuardConstant.DETAIL_GUEST_USER);
        map.put(AiGuardConstant.DETAIL_IP,
                clientIp == null || clientIp.isBlank() ? AiGuardConstant.UNKNOWN_VALUE : clientIp);
        map.put(AiGuardConstant.DETAIL_ENDPOINT, endpoint == null ? "" : endpoint);
        map.put(k1, v1);
        map.put(k2, v2);
        map.put(k3, v3);
        return map;
    }

    /**
     * 当内存降级容器条目数超过阈值时清理已过期条目，防止长期运行内存增长。
     */
    private void pruneLocalMapsIfNeeded() {
        long now = System.currentTimeMillis();
        if (localStore.size() > AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            localStore.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
        }
        if (localCounters.size() > AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            localCounters.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
        }
    }

    /**
     * 按最大长度截断文本。
     *
     * @param value  原始文本
     * @param maxLen 最大允许长度
     * @return 截断后文本
     */
    private String abbreviate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen);
    }

    /**
     * 内存降级存储的带过期时间字符串条目。
     *
     * @param value     值内容
     * @param expiresAt 毫秒过期时间戳
     */
    private record ExpiringValue(String value, long expiresAt) {
    }

    /**
     * 内存降级存储的带过期时间原子计数器。
     */
    private static final class ExpiringCounter {

        /**
         * 当前原子计数值。
         */
        private final AtomicLong value = new AtomicLong(0);

        /**
         * 毫秒过期时间戳。
         */
        private final long expiresAt;

        /**
         * 构造计数桶。
         *
         * @param expiresAt 过期毫秒时间戳
         */
        private ExpiringCounter(long expiresAt) {
            this.expiresAt = expiresAt;
        }

        /**
         * 获取原子计数器引用。
         *
         * @return 原子长整型对象
         */
        private AtomicLong value() {
            return value;
        }

        /**
         * 获取过期毫秒时间戳。
         *
         * @return 过期时间戳
         */
        private long expiresAt() {
            return expiresAt;
        }
    }
}
