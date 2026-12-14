package com.gyp.tarot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gyp.tarot.config.TarotAiGuardProperties;
import com.gyp.tarot.config.TarotAntiCrawlerProperties;
import com.gyp.tarot.config.TarotAuthProperties;
import com.gyp.tarot.controller.OracleController;
import com.gyp.tarot.entity.CrawlerDetectionLogEntity;
import com.gyp.tarot.entity.SecurityBlacklistEntity;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.AntiCrawlerConstant;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.enums.BlacklistTargetType;
import com.gyp.tarot.enums.CrawlerAction;
import com.gyp.tarot.mapper.CrawlerDetectionLogMapper;
import com.gyp.tarot.mapper.SecurityBlacklistMapper;
import com.gyp.tarot.model.BlacklistCreateRequest;
import com.gyp.tarot.model.CrawlerDetectionLogView;
import com.gyp.tarot.model.PageResponse;
import com.gyp.tarot.model.SecurityBlacklistView;
import com.gyp.tarot.model.SecuritySummaryView;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * 反爬虫检测、突发流量识别、自动封禁与管理员 IP/设备黑名单管理服务。
 */
@Service
public class AntiCrawlerService {

    /**
     * 日志记录器。
     */
    private static final Logger log = LoggerFactory.getLogger(AntiCrawlerService.class);

    /**
     * 黑名单内存快照刷新间隔（毫秒）。
     */
    private static final long SNAPSHOT_TTL_MS = 10_000L;

    /**
     * 客户端设备标识正则匹配器。
     */
    private static final Pattern DEVICE_ID_REGEX = Pattern.compile(ApiPathConstant.DEVICE_ID_PATTERN);

    /**
     * 匿名访客标识正则匹配器。
     */
    private static final Pattern VISITOR_ID_REGEX = Pattern.compile(ApiPathConstant.VISITOR_ID_PATTERN);

    /**
     * 安全黑名单持久化 Mapper。
     */
    private final SecurityBlacklistMapper blacklistMapper;

    /**
     * 爬虫检测审计日志 Mapper。
     */
    private final CrawlerDetectionLogMapper crawlerLogMapper;

    /**
     * 反爬虫规则配置属性。
     */
    private final TarotAntiCrawlerProperties properties;

    /**
     * AI 防护与代理头配置属性。
     */
    private final TarotAiGuardProperties aiGuardProperties;

    /**
     * 认证存储后端配置属性。
     */
    private final TarotAuthProperties authProperties;

    /**
     * Spring Redis 字符串模板提供器。
     */
    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;

    /**
     * 内存降级模式下的滑动计数桶缓存。
     */
    private final Map<String, ExpiringCounter> localCounters = new ConcurrentHashMap<>();

    /**
     * 内存缓存的活跃黑名单快照。
     */
    private volatile BlacklistSnapshot cachedSnapshot = BlacklistSnapshot.empty();

    /**
     * 反爬虫检测结果载体。
     *
     * @param allowed      是否放行请求
     * @param errorMessage 拦截时返回给客户端的错误文案
     */
    public record CheckResult(boolean allowed, String errorMessage) {

        /**
         * 构造放行结果。
         *
         * @return 放行结果实例
         */
        public static CheckResult pass() {
            return new CheckResult(true, null);
        }

        /**
         * 构造拦截结果。
         *
         * @param message 拦截提示文案
         * @return 拦截结果实例
         */
        public static CheckResult blocked(String message) {
            return new CheckResult(false, message);
        }
    }

    /**
     * 构造反爬虫与黑名单核心服务。
     *
     * @param blacklistMapper       黑名单 Mapper
     * @param crawlerLogMapper      爬虫日志 Mapper
     * @param properties            反爬虫配置属性
     * @param aiGuardProperties     AI 防护配置属性
     * @param authProperties        认证配置属性
     * @param redisTemplateProvider Redis 模板提供器
     */
    public AntiCrawlerService(
            SecurityBlacklistMapper blacklistMapper,
            CrawlerDetectionLogMapper crawlerLogMapper,
            TarotAntiCrawlerProperties properties,
            TarotAiGuardProperties aiGuardProperties,
            TarotAuthProperties authProperties,
            ObjectProvider<StringRedisTemplate> redisTemplateProvider
    ) {
        this.blacklistMapper = blacklistMapper;
        this.crawlerLogMapper = crawlerLogMapper;
        this.properties = properties;
        this.aiGuardProperties = aiGuardProperties;
        this.authProperties = authProperties;
        this.redisTemplateProvider = redisTemplateProvider;
    }

    /**
     * 对入站 HTTP 请求执行黑名单核查、蜜罐路径探测、User-Agent 特征及突发高频请求检测。
     *
     * @param request 当前 HTTP 请求
     * @return 检测与放行判定结果
     */
    public CheckResult inspectRequest(HttpServletRequest request) {
        if (!properties.isEnabled() || request == null) {
            return CheckResult.pass();
        }
        String clientIp = OracleController.extractClientIp(request, aiGuardProperties.isTrustProxyHeaders());
        String normalizedIp = normalizeTargetValue(clientIp);
        Set<String> deviceCandidates = resolveDeviceCandidates(request, clientIp);
        String primaryDeviceId = resolvePrimaryDeviceId(request, clientIp);
        String method = abbreviate(request.getMethod(), 16);
        String path = abbreviate(request.getRequestURI(), 255);
        String userAgent = request.getHeader(ApiPathConstant.HEADER_USER_AGENT);

        // 1. 黑名单拦截（IP 或任意设备标识命中即拦截）
        BlacklistSnapshot snapshot = getSnapshot();
        LocalDateTime now = LocalDateTime.now();
        SecurityBlacklistEntity matchedBan = findActiveBan(snapshot.ipMap().get(normalizedIp), now);
        String matchedReason = matchedBan != null
                ? AntiCrawlerConstant.REASON_BLACKLIST_IP.getValue().formatted(clientIp)
                : null;
        if (matchedBan == null) {
            for (String candidate : deviceCandidates) {
                SecurityBlacklistEntity deviceBan = findActiveBan(snapshot.deviceMap().get(candidate), now);
                if (deviceBan != null) {
                    matchedBan = deviceBan;
                    matchedReason = AntiCrawlerConstant.REASON_BLACKLIST_DEVICE.getValue().formatted(candidate);
                    break;
                }
            }
        }
        if (matchedBan != null) {
            recordBlacklistHit(matchedBan.getId(), now);
            saveCrawlerLog(
                    clientIp,
                    primaryDeviceId,
                    method,
                    path,
                    userAgent,
                    100,
                    matchedReason,
                    CrawlerAction.BLOCKED_BLACKLIST
            );
            return CheckResult.blocked(AntiCrawlerConstant.ERROR_BLACKLISTED.getValue());
        }

        // 2. 扫描器/蜜罐路径探测检测
        String lowerPath = path == null ? "" : path.toLowerCase(Locale.ROOT);
        for (String prefix : AntiCrawlerConstant.HONEYPOT_PATH_PREFIXES) {
            if (lowerPath.equals(prefix) || lowerPath.startsWith(prefix + "/") || lowerPath.startsWith(prefix + "?")) {
                recordCrawlerViolation(
                        clientIp,
                        primaryDeviceId,
                        method,
                        path,
                        userAgent,
                        100,
                        AntiCrawlerConstant.REASON_HONEYPOT_PROBE.getValue().formatted(path)
                );
                return CheckResult.blocked(AntiCrawlerConstant.ERROR_CRAWLER_BLOCKED.getValue());
            }
        }

        // 3. User-Agent 异常与爬虫签名检测
        if (properties.isBlockEmptyUserAgent() && (userAgent == null || userAgent.isBlank())) {
            recordCrawlerViolation(
                    clientIp,
                    primaryDeviceId,
                    method,
                    path,
                    userAgent,
                    80,
                    AntiCrawlerConstant.REASON_EMPTY_UA.getValue()
            );
            return CheckResult.blocked(AntiCrawlerConstant.ERROR_CRAWLER_BLOCKED.getValue());
        }
        if (properties.isBlockSuspiciousUa() && userAgent != null && !userAgent.isBlank()) {
            String lowerUa = userAgent.toLowerCase(Locale.ROOT);
            for (String sig : AntiCrawlerConstant.SUSPICIOUS_UA_SIGNATURES) {
                if (lowerUa.contains(sig)) {
                    recordCrawlerViolation(
                            clientIp,
                            primaryDeviceId,
                            method,
                            path,
                            userAgent,
                            90,
                            AntiCrawlerConstant.REASON_SUSPICIOUS_UA.getValue().formatted(sig)
                    );
                    return CheckResult.blocked(AntiCrawlerConstant.ERROR_CRAWLER_BLOCKED.getValue());
                }
            }
        }

        // 4. 突发高频请求检测（按 IP 与主设备标识双维度滑动计数）
        String burstReason = checkBurstRate(normalizedIp, primaryDeviceId);
        if (burstReason != null) {
            recordCrawlerViolation(
                    clientIp,
                    primaryDeviceId,
                    method,
                    path,
                    userAgent,
                    85,
                    burstReason
            );
            return CheckResult.blocked(AntiCrawlerConstant.ERROR_CRAWLER_BLOCKED.getValue());
        }

        return CheckResult.pass();
    }

    /**
     * 解析当前请求携带的所有候选设备标识（标准化小写），包含客户端设备头、访客头及服务端派生指纹。
     *
     * @param request  HTTP 请求对象
     * @param clientIp 客户端 IP 地址
     * @return 去重后的设备标识集合
     */
    public Set<String> resolveDeviceCandidates(HttpServletRequest request, String clientIp) {
        Set<String> candidates = new LinkedHashSet<>();
        if (request == null) {
            return candidates;
        }
        String deviceHeader = request.getHeader(ApiPathConstant.HEADER_DEVICE_ID);
        if (deviceHeader != null) {
            String trimmed = deviceHeader.trim();
            if (DEVICE_ID_REGEX.matcher(trimmed).matches()) {
                candidates.add(normalizeTargetValue(trimmed));
            }
        }
        String visitorHeader = request.getHeader(ApiPathConstant.HEADER_VISITOR_ID);
        if (visitorHeader != null) {
            String trimmed = visitorHeader.trim();
            if (VISITOR_ID_REGEX.matcher(trimmed).matches()) {
                candidates.add(normalizeTargetValue(trimmed));
            }
        }
        String fingerprint = buildServerFingerprint(
                clientIp,
                request.getHeader(ApiPathConstant.HEADER_USER_AGENT),
                request.getHeader("Accept-Language")
        );
        if (!fingerprint.isEmpty()) {
            candidates.add(normalizeTargetValue(fingerprint));
        }
        return candidates;
    }

    /**
     * 提取请求的首选主设备标识（用于日志展示与限流计数）。
     *
     * @param request  HTTP 请求对象
     * @param clientIp 客户端 IP 地址
     * @return 主设备标识
     */
    public String resolvePrimaryDeviceId(HttpServletRequest request, String clientIp) {
        if (request == null) {
            return "";
        }
        String deviceHeader = request.getHeader(ApiPathConstant.HEADER_DEVICE_ID);
        if (deviceHeader != null && DEVICE_ID_REGEX.matcher(deviceHeader.trim()).matches()) {
            return abbreviate(deviceHeader.trim(), 64);
        }
        String visitorHeader = request.getHeader(ApiPathConstant.HEADER_VISITOR_ID);
        if (visitorHeader != null && VISITOR_ID_REGEX.matcher(visitorHeader.trim()).matches()) {
            return abbreviate(visitorHeader.trim(), 64);
        }
        return buildServerFingerprint(
                clientIp,
                request.getHeader(ApiPathConstant.HEADER_USER_AGENT),
                request.getHeader("Accept-Language")
        );
    }

    /**
     * 管理员新增或激活 IP / 设备黑名单（防自我封禁，并立即刷新本地缓存）。
     *
     * @param request           创建黑名单请求参数
     * @param operatorId        当前操作管理员 ID
     * @param operatorIp        管理员当前来源 IP
     * @param operatorDeviceIds 管理员当前设备标识集合
     * @return 生效后的黑名单视图
     */
    public SecurityBlacklistView addToBlacklist(
            BlacklistCreateRequest request,
            Long operatorId,
            String operatorIp,
            Set<String> operatorDeviceIds
    ) {
        if (request == null || request.targetType() == null) {
            throw new IllegalArgumentException(AntiCrawlerConstant.ERROR_INVALID_TARGET_TYPE.getValue());
        }
        String rawTarget = request.targetValue() != null ? request.targetValue().trim() : "";
        if (rawTarget.isEmpty()) {
            throw new IllegalArgumentException(AntiCrawlerConstant.ERROR_TARGET_VALUE_BLANK.getValue());
        }
        if (rawTarget.length() > AntiCrawlerConstant.TARGET_VALUE_MAX_LEN) {
            throw new IllegalArgumentException(AntiCrawlerConstant.ERROR_TARGET_VALUE_TOO_LONG.getValue());
        }
        String normalizedTarget = normalizeTargetValue(rawTarget);
        if (request.targetType() == BlacklistTargetType.IP) {
            if (normalizedTarget.equals(normalizeTargetValue(operatorIp))) {
                throw new IllegalArgumentException(AntiCrawlerConstant.ERROR_CANNOT_BLACKLIST_SELF.getValue());
            }
        } else if (request.targetType() == BlacklistTargetType.DEVICE) {
            if (operatorDeviceIds != null && operatorDeviceIds.contains(normalizedTarget)) {
                throw new IllegalArgumentException(AntiCrawlerConstant.ERROR_CANNOT_BLACKLIST_SELF.getValue());
            }
        }

        String reason = request.reason() != null && !request.reason().isBlank()
                ? abbreviate(request.reason().trim(), 255)
                : AntiCrawlerConstant.REASON_ADMIN_MANUAL.getValue();
        LocalDateTime expiresAt = (request.durationMinutes() != null && request.durationMinutes() > 0)
                ? LocalDateTime.now().plusMinutes(request.durationMinutes())
                : null;

        SecurityBlacklistEntity saved = upsertBlacklistEntry(
                request.targetType(),
                normalizedTarget,
                reason,
                AntiCrawlerConstant.SOURCE_ADMIN,
                operatorId,
                expiresAt
        );
        invalidateCache();
        return toBlacklistView(saved);
    }

    /**
     * 管理员解除指定黑名单记录并立即刷新缓存。
     *
     * @param id 黑名单主键 ID
     */
    public void removeFromBlacklist(Long id) {
        if (id == null) {
            throw new IllegalArgumentException(AntiCrawlerConstant.ERROR_BLACKLIST_NOT_FOUND.getValue());
        }
        SecurityBlacklistEntity existing = blacklistMapper.selectById(id);
        if (existing == null) {
            throw new IllegalArgumentException(AntiCrawlerConstant.ERROR_BLACKLIST_NOT_FOUND.getValue());
        }
        blacklistMapper.deleteById(id);
        invalidateCache();
    }

    /**
     * 分页查询黑名单列表（支持按目标类型、启用状态与关键词筛选）。
     *
     * @param page       页码
     * @param size       每页条数
     * @param targetType 目标类型筛选
     * @param activeOnly 是否仅显示当前有效记录
     * @param keyword    目标值/原因关键词
     * @return 黑名单分页视图
     */
    public PageResponse<SecurityBlacklistView> listBlacklist(
            long page,
            long size,
            BlacklistTargetType targetType,
            Boolean activeOnly,
            String keyword
    ) {
        long safePage = Math.max(page, ApiPathConstant.MIN_PAGE);
        long safeSize = Math.min(Math.max(size, ApiPathConstant.MIN_PAGE_SIZE), ApiPathConstant.MAX_PAGE_SIZE);
        String kw = keyword != null && !keyword.isBlank() ? keyword.trim() : null;

        LambdaQueryWrapper<SecurityBlacklistEntity> wrapper = new LambdaQueryWrapper<SecurityBlacklistEntity>()
                .eq(targetType != null, SecurityBlacklistEntity::getTargetType, targetType)
                .eq(Boolean.TRUE.equals(activeOnly), SecurityBlacklistEntity::getActive, true)
                .and(kw != null, q -> q.like(SecurityBlacklistEntity::getTargetValue, kw)
                        .or()
                        .like(SecurityBlacklistEntity::getReason, kw))
                .orderByDesc(SecurityBlacklistEntity::getId);

        Page<SecurityBlacklistEntity> result = blacklistMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<SecurityBlacklistView> views = result.getRecords().stream()
                .map(this::toBlacklistView)
                .toList();
        return new PageResponse<>(result.getCurrent(), result.getSize(), result.getTotal(), views);
    }

    /**
     * 分页查询爬虫检测与黑名单拦截审计日志。
     *
     * @param page    页码
     * @param size    每页条数
     * @param keyword IP / 设备 / 路径 / 原因关键词
     * @param action  处置动作筛选
     * @return 爬虫拦截日志分页视图
     */
    public PageResponse<CrawlerDetectionLogView> listCrawlerLogs(
            long page,
            long size,
            String keyword,
            CrawlerAction action
    ) {
        long safePage = Math.max(page, ApiPathConstant.MIN_PAGE);
        long safeSize = Math.min(Math.max(size, ApiPathConstant.MIN_PAGE_SIZE), ApiPathConstant.MAX_PAGE_SIZE);
        String kw = keyword != null && !keyword.isBlank() ? keyword.trim() : null;

        LambdaQueryWrapper<CrawlerDetectionLogEntity> wrapper = new LambdaQueryWrapper<CrawlerDetectionLogEntity>()
                .eq(action != null, CrawlerDetectionLogEntity::getAction, action)
                .and(kw != null, q -> q.like(CrawlerDetectionLogEntity::getIpAddress, kw)
                        .or()
                        .like(CrawlerDetectionLogEntity::getDeviceId, kw)
                        .or()
                        .like(CrawlerDetectionLogEntity::getPath, kw)
                        .or()
                        .like(CrawlerDetectionLogEntity::getReason, kw))
                .orderByDesc(CrawlerDetectionLogEntity::getId);

        Page<CrawlerDetectionLogEntity> result = crawlerLogMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<CrawlerDetectionLogView> views = result.getRecords().stream()
                .map(item -> new CrawlerDetectionLogView(
                        item.getId(),
                        item.getIpAddress(),
                        item.getDeviceId(),
                        item.getMethod(),
                        item.getPath(),
                        item.getUserAgent(),
                        item.getRiskScore() != null ? item.getRiskScore() : 0,
                        item.getReason(),
                        item.getAction(),
                        item.getCreatedAt()
                ))
                .toList();
        return new PageResponse<>(result.getCurrent(), result.getSize(), result.getTotal(), views);
    }

    /**
     * 获取管理后台反爬虫与黑名单统计摘要。
     *
     * @return 安全统计摘要视图
     */
    public SecuritySummaryView getSecuritySummary() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        long activeIpBans = countSafe(blacklistMapper.selectCount(
                new LambdaQueryWrapper<SecurityBlacklistEntity>()
                        .eq(SecurityBlacklistEntity::getTargetType, BlacklistTargetType.IP)
                        .eq(SecurityBlacklistEntity::getActive, true)
                        .and(q -> q.isNull(SecurityBlacklistEntity::getExpiresAt)
                                .or()
                                .gt(SecurityBlacklistEntity::getExpiresAt, now))
        ));
        long activeDeviceBans = countSafe(blacklistMapper.selectCount(
                new LambdaQueryWrapper<SecurityBlacklistEntity>()
                        .eq(SecurityBlacklistEntity::getTargetType, BlacklistTargetType.DEVICE)
                        .eq(SecurityBlacklistEntity::getActive, true)
                        .and(q -> q.isNull(SecurityBlacklistEntity::getExpiresAt)
                                .or()
                                .gt(SecurityBlacklistEntity::getExpiresAt, now))
        ));
        long todayBlocks = countSafe(crawlerLogMapper.selectCount(
                new LambdaQueryWrapper<CrawlerDetectionLogEntity>()
                        .ge(CrawlerDetectionLogEntity::getCreatedAt, todayStart)
        ));
        long totalAutoBans = countSafe(crawlerLogMapper.selectCount(
                new LambdaQueryWrapper<CrawlerDetectionLogEntity>()
                        .eq(CrawlerDetectionLogEntity::getAction, CrawlerAction.AUTO_BANNED)
        ));
        return new SecuritySummaryView(activeIpBans, activeDeviceBans, todayBlocks, totalAutoBans);
    }

    /**
     * 清空内存计数器并强制刷新黑名单缓存（供单元测试隔离使用）。
     */
    public void resetInMemoryCountersForTest() {
        localCounters.clear();
        invalidateCache();
    }

    /**
     * 刷新本地黑名单快照缓存。
     */
    public void invalidateCache() {
        cachedSnapshot = BlacklistSnapshot.empty();
    }

    /**
     * 检查 IP 与设备标识是否突破 10 秒或 1 分钟突发请求阈值。
     *
     * @param normalizedIp    标准化 IP
     * @param primaryDeviceId 主设备标识
     * @return 超限时返回拦截原因，否则返回 {@code null}
     */
    private String checkBurstRate(String normalizedIp, String primaryDeviceId) {
        long slot10s = System.currentTimeMillis() / 10_000L;
        String slot1m = LocalDateTime.now().format(DateTimeFormatter.ofPattern(AiGuardConstant.MIN_BUCKET_PATTERN));

        if (!normalizedIp.isEmpty()) {
            long ip10s = incrementCounter(
                    AntiCrawlerConstant.REDIS_RATE_10S_PREFIX + "ip:" + normalizedIp + ":" + slot10s,
                    Duration.ofSeconds(20)
            );
            if (ip10s > properties.getMaxRequestsPer10Seconds()) {
                return AntiCrawlerConstant.REASON_BURST_10S.getValue().formatted(ip10s);
            }
            long ip1m = incrementCounter(
                    AntiCrawlerConstant.REDIS_RATE_1M_PREFIX + "ip:" + normalizedIp + ":" + slot1m,
                    Duration.ofMinutes(2)
            );
            if (ip1m > properties.getMaxRequestsPerMinute()) {
                return AntiCrawlerConstant.REASON_BURST_1M.getValue().formatted(ip1m);
            }
        }
        String normDev = normalizeTargetValue(primaryDeviceId);
        if (!normDev.isEmpty()) {
            long dev10s = incrementCounter(
                    AntiCrawlerConstant.REDIS_RATE_10S_PREFIX + "dev:" + normDev + ":" + slot10s,
                    Duration.ofSeconds(20)
            );
            if (dev10s > properties.getMaxRequestsPer10Seconds()) {
                return AntiCrawlerConstant.REASON_BURST_10S.getValue().formatted(dev10s);
            }
            long dev1m = incrementCounter(
                    AntiCrawlerConstant.REDIS_RATE_1M_PREFIX + "dev:" + normDev + ":" + slot1m,
                    Duration.ofMinutes(2)
            );
            if (dev1m > properties.getMaxRequestsPerMinute()) {
                return AntiCrawlerConstant.REASON_BURST_1M.getValue().formatted(dev1m);
            }
        }
        return null;
    }

    /**
     * 记录一次爬虫违规拦截并累计 10 分钟违规计数，达到阈值时自动将来源 IP 列入临时黑名单。
     *
     * @param clientIp        来源 IP
     * @param primaryDeviceId 主设备标识
     * @param method          HTTP 方法
     * @param path            请求路径
     * @param userAgent       User-Agent
     * @param riskScore       风险评分
     * @param reason          拦截原因
     */
    private void recordCrawlerViolation(
            String clientIp,
            String primaryDeviceId,
            String method,
            String path,
            String userAgent,
            int riskScore,
            String reason
    ) {
        String normalizedIp = normalizeTargetValue(clientIp);
        CrawlerAction action = CrawlerAction.BLOCKED_CRAWLER;
        if (!normalizedIp.isEmpty() && properties.getAutoBanThreshold() > 0) {
            LocalDateTime now = LocalDateTime.now();
            String tenMinSlot = now.format(DateTimeFormatter.ofPattern(AiGuardConstant.HOUR_BUCKET_PATTERN))
                    + "_" + (now.getMinute() / 10);
            long strikes = incrementCounter(
                    AntiCrawlerConstant.REDIS_STRIKE_PREFIX + normalizedIp + ":" + tenMinSlot,
                    Duration.ofMinutes(15)
            );
            if (strikes >= properties.getAutoBanThreshold()) {
                action = CrawlerAction.AUTO_BANNED;
                LocalDateTime expiresAt = properties.getAutoBanMinutes() > 0
                        ? now.plusMinutes(properties.getAutoBanMinutes())
                        : null;
                upsertBlacklistEntry(
                        BlacklistTargetType.IP,
                        normalizedIp,
                        abbreviate(AntiCrawlerConstant.REASON_AUTO_BAN_CRAWLER.getValue().formatted(reason), 255),
                        AntiCrawlerConstant.SOURCE_AUTO_CRAWLER,
                        null,
                        expiresAt
                );
                invalidateCache();
            }
        }
        saveCrawlerLog(clientIp, primaryDeviceId, method, path, userAgent, riskScore, reason, action);
    }

    /**
     * 插入或重新激活一条黑名单记录。
     *
     * @param targetType  目标类型
     * @param targetValue 标准化目标值
     * @param reason      封禁原因
     * @param source      来源标识
     * @param operatorId  操作管理员 ID
     * @param expiresAt   到期时间
     * @return 保存后的黑名单实体
     */
    private SecurityBlacklistEntity upsertBlacklistEntry(
            BlacklistTargetType targetType,
            String targetValue,
            String reason,
            String source,
            Long operatorId,
            LocalDateTime expiresAt
    ) {
        SecurityBlacklistEntity existing = blacklistMapper.selectOne(
                new LambdaQueryWrapper<SecurityBlacklistEntity>()
                        .eq(SecurityBlacklistEntity::getTargetType, targetType)
                        .eq(SecurityBlacklistEntity::getTargetValue, targetValue)
                        .last(AuthConstant.SQL_LIMIT_1)
        );
        if (existing != null) {
            existing.setReason(reason);
            existing.setSource(source);
            existing.setOperatorId(operatorId);
            existing.setActive(true);
            existing.setExpiresAt(expiresAt);
            blacklistMapper.updateById(existing);
            return existing;
        }
        SecurityBlacklistEntity entity = new SecurityBlacklistEntity();
        entity.setTargetType(targetType);
        entity.setTargetValue(targetValue);
        entity.setReason(reason);
        entity.setSource(source);
        entity.setOperatorId(operatorId);
        entity.setActive(true);
        entity.setExpiresAt(expiresAt);
        entity.setHitCount(0L);
        blacklistMapper.insert(entity);
        return entity;
    }

    /**
     * 累加指定黑名单条目的拦截命中计数并刷新最近命中时间。
     *
     * @param blacklistId 黑名单主键 ID
     * @param hitTime     命中时间
     */
    private void recordBlacklistHit(Long blacklistId, LocalDateTime hitTime) {
        try {
            blacklistMapper.update(
                    null,
                    new LambdaUpdateWrapper<SecurityBlacklistEntity>()
                            .eq(SecurityBlacklistEntity::getId, blacklistId)
                            .set(SecurityBlacklistEntity::getLastHitAt, hitTime)
                            .setSql("hit_count = COALESCE(hit_count, 0) + 1")
            );
        } catch (Exception ex) {
            log.debug("更新黑名单命中计数跳过: {}", ex.getMessage());
        }
    }

    /**
     * 安全写入一条爬虫拦截审计日志。
     *
     * @param clientIp  来源 IP
     * @param deviceId  主设备标识
     * @param method    HTTP 方法
     * @param path      请求路径
     * @param userAgent User-Agent
     * @param riskScore 风险评分
     * @param reason    判定原因
     * @param action    处置动作
     */
    private void saveCrawlerLog(
            String clientIp,
            String deviceId,
            String method,
            String path,
            String userAgent,
            int riskScore,
            String reason,
            CrawlerAction action
    ) {
        try {
            CrawlerDetectionLogEntity entity = new CrawlerDetectionLogEntity();
            entity.setIpAddress(abbreviate(clientIp, 64));
            entity.setDeviceId(abbreviate(deviceId, 64));
            entity.setMethod(abbreviate(method != null ? method : "GET", 16));
            entity.setPath(abbreviate(path != null ? path : "/", 255));
            entity.setUserAgent(abbreviate(userAgent, 512));
            entity.setRiskScore(riskScore);
            entity.setReason(abbreviate(reason, 255));
            entity.setAction(action);
            crawlerLogMapper.insert(entity);
        } catch (Exception ex) {
            log.debug("写入爬虫拦截日志跳过: {}", ex.getMessage());
        }
    }

    /**
     * 获取有效黑名单快照，若缓存过期则从数据库重载。
     *
     * @return 黑名单快照
     */
    private BlacklistSnapshot getSnapshot() {
        BlacklistSnapshot current = cachedSnapshot;
        long nowMs = System.currentTimeMillis();
        if (current.loadedAtMs() > 0 && (nowMs - current.loadedAtMs()) < SNAPSHOT_TTL_MS) {
            return current;
        }
        synchronized (this) {
            current = cachedSnapshot;
            if (current.loadedAtMs() > 0 && (nowMs - current.loadedAtMs()) < SNAPSHOT_TTL_MS) {
                return current;
            }
            List<SecurityBlacklistEntity> activeList = blacklistMapper.selectList(
                    new LambdaQueryWrapper<SecurityBlacklistEntity>()
                            .eq(SecurityBlacklistEntity::getActive, true)
            );
            Map<String, SecurityBlacklistEntity> ipMap = new HashMap<>();
            Map<String, SecurityBlacklistEntity> devMap = new HashMap<>();
            LocalDateTime now = LocalDateTime.now();
            for (SecurityBlacklistEntity entry : activeList) {
                if (entry.getExpiresAt() != null && entry.getExpiresAt().isBefore(now)) {
                    continue;
                }
                String key = normalizeTargetValue(entry.getTargetValue());
                if (entry.getTargetType() == BlacklistTargetType.IP) {
                    ipMap.put(key, entry);
                } else if (entry.getTargetType() == BlacklistTargetType.DEVICE) {
                    devMap.put(key, entry);
                }
            }
            BlacklistSnapshot refreshed = new BlacklistSnapshot(Map.copyOf(ipMap), Map.copyOf(devMap), nowMs);
            cachedSnapshot = refreshed;
            return refreshed;
        }
    }

    /**
     * 校验候选黑名单实体是否仍处于有效期内。
     *
     * @param entity 黑名单实体
     * @param now    当前时间
     * @return 未过期则返回该实体，否则返回 {@code null}
     */
    private SecurityBlacklistEntity findActiveBan(SecurityBlacklistEntity entity, LocalDateTime now) {
        if (entity == null || !Boolean.TRUE.equals(entity.getActive())) {
            return null;
        }
        if (entity.getExpiresAt() != null && entity.getExpiresAt().isBefore(now)) {
            return null;
        }
        return entity;
    }

    /**
     * 在 Redis（优先）或内存降级缓存中执行滑动计数自增。
     *
     * @param key 计数键名
     * @param ttl 过期时间
     * @return 自增后的计数值
     */
    private long incrementCounter(String key, Duration ttl) {
        StringRedisTemplate redis = activeRedis();
        if (redis != null) {
            Long value = redis.opsForValue().increment(key);
            if (value != null && value == 1L) {
                redis.expire(key, ttl);
            }
            return value != null ? value : 1L;
        }
        long now = System.currentTimeMillis();
        if (localCounters.size() >= AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            localCounters.entrySet().removeIf(entry -> entry.getValue().expiresAt() < now);
        }
        long expiresAt = now + ttl.toMillis();
        ExpiringCounter counter = localCounters.compute(key, (k, existing) -> {
            if (existing == null || existing.expiresAt() < now) {
                return new ExpiringCounter(new AtomicLong(1L), expiresAt);
            }
            existing.counter().incrementAndGet();
            return existing;
        });
        return counter.counter().get();
    }

    /**
     * 返回当前可用的 Redis 字符串模板（内存模式下返回 {@code null}）。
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
     * 根据 IP、User-Agent 与 Accept-Language 计算服务端兜底设备指纹。
     *
     * @param ip       客户端 IP
     * @param ua       客户端 User-Agent
     * @param acceptLg 语言请求头
     * @return 带有 {@code fp_} 前缀的设备指纹
     */
    private String buildServerFingerprint(String ip, String ua, String acceptLg) {
        String raw = (ip == null ? "" : ip)
                + AuthConstant.PAYLOAD_DELIM + (ua == null ? "" : ua)
                + AuthConstant.PAYLOAD_DELIM + (acceptLg == null ? "" : acceptLg);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(StandardCharsets.UTF_8));
            return AntiCrawlerConstant.DEVICE_FP_PREFIX + HexFormat.of().formatHex(digest, 0, 12);
        } catch (NoSuchAlgorithmException ex) {
            return "";
        }
    }

    /**
     * 标准化黑名单目标值（去空白并转为小写）。
     *
     * @param value 原始目标值
     * @return 标准化字符串
     */
    private String normalizeTargetValue(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * 将黑名单实体转换为后台管理视图。
     *
     * @param entity 黑名单实体
     * @return 黑名单视图
     */
    private SecurityBlacklistView toBlacklistView(SecurityBlacklistEntity entity) {
        return new SecurityBlacklistView(
                entity.getId(),
                entity.getTargetType(),
                entity.getTargetValue(),
                entity.getReason(),
                entity.getSource(),
                entity.getOperatorId(),
                Boolean.TRUE.equals(entity.getActive()),
                entity.getExpiresAt(),
                entity.getHitCount() != null ? entity.getHitCount() : 0L,
                entity.getLastHitAt(),
                entity.getCreatedAt()
        );
    }

    /**
     * 将可能为空的计数值转换为非负长整型。
     *
     * @param value 数据库计数值
     * @return 计数结果
     */
    private long countSafe(Long value) {
        return value != null ? value : 0L;
    }

    /**
     * 按数据库列宽截断文本。
     *
     * @param value  原始字符串
     * @param maxLen 最大允许长度
     * @return 截断后字符串
     */
    private String abbreviate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen);
    }

    /**
     * 内存缓存黑名单快照结构。
     *
     * @param ipMap      IP 黑名单映射
     * @param deviceMap  设备黑名单映射
     * @param loadedAtMs 快照加载时间戳
     */
    private record BlacklistSnapshot(
            Map<String, SecurityBlacklistEntity> ipMap,
            Map<String, SecurityBlacklistEntity> deviceMap,
            long loadedAtMs
    ) {
        private static BlacklistSnapshot empty() {
            return new BlacklistSnapshot(Map.of(), Map.of(), 0L);
        }
    }

    /**
     * 内存计数桶值对象。
     *
     * @param counter   原子计数器
     * @param expiresAt 过期时间戳
     */
    private record ExpiringCounter(AtomicLong counter, long expiresAt) {
    }
}
