package com.gyp.tarot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gyp.tarot.config.TarotAuthProperties;
import com.gyp.tarot.entity.TarotCardEntity;
import com.gyp.tarot.enums.AgentConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.enums.DeckScope;
import com.gyp.tarot.mapper.TarotCardMapper;
import com.gyp.tarot.model.DailySingleDrawStatusView;
import com.gyp.tarot.model.TarotCard;
import com.gyp.tarot.security.AuthenticatedUser;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 每日单牌（游客离线单牌与 AI 单牌指引）每日一次配额控制与今日结果持久化服务。
 */
@Service
public class DailySingleDrawService {

    /**
     * 抢占每日配额期间的临时占位标识。
     */
    private static final String CLAIM_PENDING = "PENDING";

    /**
     * 塔罗抽牌核心服务。
     */
    private final TarotDeckService tarotDeckService;

    /**
     * 塔罗牌元数据 Mapper。
     */
    private final TarotCardMapper tarotCardMapper;

    /**
     * 认证与存储后端配置属性。
     */
    private final TarotAuthProperties authProperties;

    /**
     * Redis 字符串模板提供器。
     */
    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;

    /**
     * 内存降级模式下的每日配额与今日牌面缓存。
     */
    private final Map<String, ExpiringEntry> localStore = new ConcurrentHashMap<>();

    /**
     * 构造每日单牌配额控制服务。
     *
     * @param tarotDeckService      塔罗抽牌核心服务
     * @param tarotCardMapper       塔罗牌元数据 Mapper
     * @param authProperties        认证配置属性
     * @param redisTemplateProvider Redis 模板提供器
     */
    public DailySingleDrawService(
            TarotDeckService tarotDeckService,
            TarotCardMapper tarotCardMapper,
            TarotAuthProperties authProperties,
            ObjectProvider<StringRedisTemplate> redisTemplateProvider
    ) {
        this.tarotDeckService = tarotDeckService;
        this.tarotCardMapper = tarotCardMapper;
        this.authProperties = authProperties;
        this.redisTemplateProvider = redisTemplateProvider;
    }

    /**
     * 查询当前用户或游客（按设备标识 + 来源 IP）今日离线单牌抽取状态及牌面快照。
     *
     * @param currentUser 当前已登录用户（游客为 {@code null}）
     * @param clientIp    客户端 IP
     * @param deviceId    主设备标识
     * @return 今日单牌抽取状态视图
     */
    public DailySingleDrawStatusView getTodayStatus(AuthenticatedUser currentUser, String clientIp, String deviceId) {
        LocalDate today = LocalDate.now();
        List<String> keys = buildOfflineKeys(today, currentUser, clientIp, deviceId);
        for (String key : keys) {
            String stored = readValue(key);
            if (stored != null && !stored.isBlank()) {
                TarotCard card = parseStoredCard(stored);
                return new DailySingleDrawStatusView(true, today.toString(), card);
            }
        }
        return new DailySingleDrawStatusView(false, today.toString(), null);
    }

    /**
     * 为当前用户或游客抽取今日唯一一次离线单牌（当今日已抽取时抛出 HTTP 429）。
     *
     * @param scope       抽牌范围
     * @param currentUser 当前已登录用户（游客为 {@code null}）
     * @param clientIp    客户端 IP
     * @param deviceId    主设备标识
     * @return 单张塔罗牌列表
     */
    public List<TarotCard> drawDailySingleCard(
            DeckScope scope,
            AuthenticatedUser currentUser,
            String clientIp,
            String deviceId
    ) {
        LocalDate today = LocalDate.now();
        List<String> keys = buildOfflineKeys(today, currentUser, clientIp, deviceId);
        for (String key : keys) {
            if (readValue(key) != null) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        AgentConstant.ERROR_DAILY_SINGLE_ALREADY_DRAWN.getValue()
                );
            }
        }

        Duration ttl = ttlUntilMidnight();
        List<String> claimedKeys = new ArrayList<>();
        try {
            for (String key : keys) {
                if (!tryClaimKey(key, CLAIM_PENDING, ttl)) {
                    releaseKeys(claimedKeys);
                    throw new ResponseStatusException(
                            HttpStatus.TOO_MANY_REQUESTS,
                            AgentConstant.ERROR_DAILY_SINGLE_ALREADY_DRAWN.getValue()
                    );
                }
                claimedKeys.add(key);
            }

            List<TarotCard> drawn = tarotDeckService.drawCards(1, scope);
            TarotCard card = drawn.get(0);
            String payload = card.code() + AuthConstant.PAYLOAD_DELIM + card.reversed();
            for (String key : keys) {
                writeValue(key, payload, ttl);
            }
            return drawn;
        } catch (RuntimeException ex) {
            releaseKeys(claimedKeys);
            throw ex;
        }
    }

    /**
     * 原子抢占已登录用户今日「单牌每日指引（single_card）」AI 解牌配额。
     *
     * @param userId 用户主键 ID
     * @return {@code true} 表示成功抢占今日配额，{@code false} 表示今日已使用过
     */
    public boolean tryAcquireDailyAiSingleQuota(Long userId) {
        if (userId == null) {
            return true;
        }
        String key = buildAiSingleKey(LocalDate.now(), userId);
        return tryClaimKey(key, AuthConstant.FLAG_ONE, ttlUntilMidnight());
    }

    /**
     * 当大模型调用异常失败时释放已抢占的今日 AI 单牌配额，避免失败请求消耗用户每日次数。
     *
     * @param userId 用户主键 ID
     */
    public void releaseDailyAiSingleQuota(Long userId) {
        if (userId == null) {
            return;
        }
        releaseKeys(List.of(buildAiSingleKey(LocalDate.now(), userId)));
    }

    /**
     * 清空内存降级模式下的配额缓存（供单元测试隔离使用）。
     */
    public void resetInMemoryForTest() {
        localStore.clear();
    }

    /**
     * 生成今日离线单牌配额校验键集合：已登录用户绑定 {@code userId}，游客同时绑定设备标识与 IP。
     */
    private List<String> buildOfflineKeys(
            LocalDate date,
            AuthenticatedUser currentUser,
            String clientIp,
            String deviceId
    ) {
        String dateSlot = date.format(DateTimeFormatter.BASIC_ISO_DATE);
        if (currentUser != null && currentUser.userId() != null) {
            return List.of(AgentConstant.REDIS_DAILY_SINGLE_PREFIX + dateSlot + ":user:" + currentUser.userId());
        }
        Set<String> keys = new LinkedHashSet<>();
        String normDev = normalizeSegment(deviceId);
        if (!normDev.isEmpty()) {
            keys.add(AgentConstant.REDIS_DAILY_SINGLE_PREFIX + dateSlot + ":dev:" + normDev);
        }
        String normIp = normalizeSegment(clientIp);
        if (!normIp.isEmpty()) {
            keys.add(AgentConstant.REDIS_DAILY_SINGLE_PREFIX + dateSlot + ":ip:" + normIp);
        }
        if (keys.isEmpty()) {
            keys.add(AgentConstant.REDIS_DAILY_SINGLE_PREFIX + dateSlot + ":anon");
        }
        return List.copyOf(keys);
    }

    /**
     * 生成今日 AI 单牌指引配额键。
     */
    private String buildAiSingleKey(LocalDate date, Long userId) {
        return AgentConstant.REDIS_DAILY_AI_SINGLE_PREFIX
                + date.format(DateTimeFormatter.BASIC_ISO_DATE)
                + ":user:"
                + userId;
    }

    /**
     * 解析缓存中保存的 {@code code|reversed} 为完整的 {@link TarotCard} 视图。
     */
    private TarotCard parseStoredCard(String stored) {
        if (stored == null || CLAIM_PENDING.equals(stored)) {
            return null;
        }
        String[] parts = stored.split(AuthConstant.PAYLOAD_SPLIT_REGEX, 2);
        if (parts.length == 0 || parts[0].isBlank()) {
            return null;
        }
        String code = parts[0].trim();
        boolean reversed = parts.length > 1 && Boolean.parseBoolean(parts[1].trim());
        TarotCardEntity entity = tarotCardMapper.selectOne(
                new LambdaQueryWrapper<TarotCardEntity>()
                        .eq(TarotCardEntity::getCode, code)
                        .last(AuthConstant.SQL_LIMIT_1)
        );
        return entity != null ? entity.toCard(reversed) : null;
    }

    /**
     * 计算距离次日零点的有效过期时长（保底 60 秒防止跨零点瞬时 TTL 为 0）。
     */
    private Duration ttlUntilMidnight() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextMidnight = LocalDate.now().plusDays(1).atStartOfDay();
        long seconds = Duration.between(now, nextMidnight).getSeconds();
        return Duration.ofSeconds(Math.max(seconds, 60L));
    }

    /**
     * 读取指定配额键的值（Redis 模式优先，否则读取内存缓存并惰性清理过期条目）。
     *
     * @param key 配额键名
     * @return 存储值或 {@code null}
     */
    private String readValue(String key) {
        StringRedisTemplate redis = activeRedis();
        if (redis != null) {
            return redis.opsForValue().get(key);
        }
        cleanupLocalIfNeeded();
        ExpiringEntry entry = localStore.get(key);
        if (entry == null || entry.expiresAt() < System.currentTimeMillis()) {
            if (entry != null) {
                localStore.remove(key, entry);
            }
            return null;
        }
        return entry.value();
    }

    /**
     * 原子尝试抢占今日配额键。
     *
     * @param key   配额键名
     * @param value 写入值
     * @param ttl   有效时长
     * @return {@code true} 表示抢占成功
     */
    private boolean tryClaimKey(String key, String value, Duration ttl) {
        StringRedisTemplate redis = activeRedis();
        if (redis != null) {
            return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, value, ttl));
        }
        cleanupLocalIfNeeded();
        long now = System.currentTimeMillis();
        long expiresAt = now + ttl.toMillis();
        boolean[] claimed = {false};
        localStore.compute(key, (k, existing) -> {
            if (existing == null || existing.expiresAt() < now) {
                claimed[0] = true;
                return new ExpiringEntry(value, expiresAt);
            }
            return existing;
        });
        return claimed[0];
    }

    /**
     * 向配额键写入结果载荷并设置过期时间。
     *
     * @param key   配额键名
     * @param value 结果载荷
     * @param ttl   有效时长
     */
    private void writeValue(String key, String value, Duration ttl) {
        StringRedisTemplate redis = activeRedis();
        if (redis != null) {
            redis.opsForValue().set(key, value, ttl);
            return;
        }
        localStore.put(key, new ExpiringEntry(value, System.currentTimeMillis() + ttl.toMillis()));
    }

    /**
     * 释放指定配额键列表。
     *
     * @param keys 待释放键列表
     */
    private void releaseKeys(List<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        StringRedisTemplate redis = activeRedis();
        if (redis != null) {
            redis.delete(keys);
            return;
        }
        for (String key : keys) {
            localStore.remove(key);
        }
    }

    /**
     * 获取当前启用的 Redis 字符串模板（内存模式下返回 {@code null}）。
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
     * 当内存配额缓存达到阈值时批量清理过期条目。
     */
    private void cleanupLocalIfNeeded() {
        if (localStore.size() >= AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            long now = System.currentTimeMillis();
            localStore.entrySet().removeIf(entry -> entry.getValue().expiresAt() < now);
        }
    }

    /**
     * 标准化身份键片段（去空白并转为小写）。
     *
     * @param raw 原始片段
     * @return 标准化文本
     */
    private String normalizeSegment(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * 内存缓存过期条目。
     *
     * @param value     缓存值
     * @param expiresAt 过期时间戳（毫秒）
     */
    private record ExpiringEntry(String value, long expiresAt) {
    }
}
