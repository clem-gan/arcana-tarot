package com.gyp.tarot.security;

import com.gyp.tarot.enums.AuthConstant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 内存版认证状态存储实现，仅在 {@code tarot.auth.store-type=memory}（如自动化测试）时启用。
 */
@Component
@ConditionalOnProperty(name = AuthConstant.PROP_AUTH_STORE_TYPE, havingValue = AuthConstant.STORE_TYPE_MEMORY)
public class InMemoryAuthStore implements AuthStore {

    /**
     * 带绝对过期时间的内存缓存值包装器。
     *
     * @param value     缓存值对象
     * @param expiresAt 过期时间戳
     * @param <T>       值类型
     */
    private record ExpiringValue<T>(T value, Instant expiresAt) {
        /**
         * 判断当前缓存条目是否已经过期。
         *
         * @return {@code true} 表示已过期
         */
        boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }

    /**
     * 登录令牌至认证用户主体的并发映射。
     */
    private final ConcurrentHashMap<String, ExpiringValue<AuthenticatedUser>> tokens = new ConcurrentHashMap<>();

    /**
     * 用户 ID 至活跃令牌集合的映射。
     */
    private final ConcurrentHashMap<Long, Set<String>> userTokens = new ConcurrentHashMap<>();

    /**
     * 用户名粒度注册锁映射。
     */
    private final ConcurrentHashMap<String, ExpiringValue<String>> regLocks = new ConcurrentHashMap<>();

    /**
     * 验证码映射表。
     */
    private final ConcurrentHashMap<String, ExpiringValue<String>> regCodes = new ConcurrentHashMap<>();

    /**
     * 验证码发送冷却时间映射表。
     */
    private final ConcurrentHashMap<String, Instant> regCooldowns = new ConcurrentHashMap<>();

    /**
     * 登录连续失败次数映射表。
     */
    private final ConcurrentHashMap<String, ExpiringValue<AtomicInteger>> loginFails = new ConcurrentHashMap<>();

    /**
     * 登录锁定截止时间映射表。
     */
    private final ConcurrentHashMap<String, Instant> loginLocks = new ConcurrentHashMap<>();

    /**
     * 接口限流时间桶计数映射表。
     */
    private final ConcurrentHashMap<String, ExpiringValue<AtomicLong>> rateCounters = new ConcurrentHashMap<>();

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveToken(String token, AuthenticatedUser user, Duration ttl) {
        pruneIfNeeded();
        tokens.put(token, new ExpiringValue<>(user, Instant.now().plus(ttl)));
        userTokens.computeIfAbsent(user.userId(), id -> ConcurrentHashMap.newKeySet()).add(token);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<AuthenticatedUser> getUserByToken(String token, Duration slidingTtlOrNull) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        ExpiringValue<AuthenticatedUser> entry = tokens.get(token);
        if (entry == null || entry.isExpired()) {
            tokens.remove(token);
            return Optional.empty();
        }
        if (slidingTtlOrNull != null && !slidingTtlOrNull.isZero() && !slidingTtlOrNull.isNegative()) {
            tokens.put(token, new ExpiringValue<>(entry.value(), Instant.now().plus(slidingTtlOrNull)));
        }
        return Optional.of(entry.value());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void revokeToken(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        ExpiringValue<AuthenticatedUser> removed = tokens.remove(token);
        if (removed != null) {
            Set<String> set = userTokens.get(removed.value().userId());
            if (set != null) {
                set.remove(token);
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void revokeAllUserTokens(Long userId) {
        if (userId == null) {
            return;
        }
        Set<String> set = userTokens.remove(userId);
        if (set != null) {
            for (String token : set) {
                tokens.remove(token);
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String tryAcquireRegisterLockToken(String username, Duration ttl) {
        pruneIfNeeded();
        String key = normalize(username);
        Instant now = Instant.now();
        String lockToken = UUID.randomUUID().toString();
        AtomicBoolean acquired = new AtomicBoolean(false);
        regLocks.compute(key, (k, existing) -> {
            if (existing == null || existing.isExpired()) {
                acquired.set(true);
                return new ExpiringValue<>(lockToken, now.plus(ttl));
            }
            return existing;
        });
        return acquired.get() ? lockToken : null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void releaseRegisterLock(String username, String lockToken) {
        if (lockToken == null || lockToken.isBlank()) {
            return;
        }
        String key = normalize(username);
        regLocks.computeIfPresent(key, (k, existing) -> lockToken.equals(existing.value()) ? null : existing);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void releaseRegisterLock(String username) {
        regLocks.remove(normalize(username));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean tryAcquireCodeCooldown(String purpose, String target, Duration cooldownTtl) {
        pruneIfNeeded();
        if (cooldownTtl == null || cooldownTtl.isZero() || cooldownTtl.isNegative()) {
            return true;
        }
        String key = purposeKey(purpose, target);
        Instant now = Instant.now();
        AtomicBoolean acquired = new AtomicBoolean(false);
        regCooldowns.compute(key, (k, existing) -> {
            if (existing == null || !existing.isAfter(now)) {
                acquired.set(true);
                return now.plus(cooldownTtl);
            }
            return existing;
        });
        return acquired.get();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void releaseCodeCooldown(String purpose, String target) {
        regCooldowns.remove(purposeKey(purpose, target));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isCodeInCooldown(String purpose, String target) {
        String key = purposeKey(purpose, target);
        Instant exp = regCooldowns.get(key);
        if (exp == null || Instant.now().isAfter(exp)) {
            regCooldowns.remove(key);
            return false;
        }
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveCode(String purpose, String target, String code, Duration codeTtl, Duration cooldownTtl) {
        pruneIfNeeded();
        String key = purposeKey(purpose, target);
        Instant now = Instant.now();
        regCodes.put(key, new ExpiringValue<>(code, now.plus(codeTtl)));
        if (cooldownTtl != null && !cooldownTtl.isZero() && !cooldownTtl.isNegative()) {
            regCooldowns.put(key, now.plus(cooldownTtl));
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean verifyAndConsumeCode(String purpose, String target, String code) {
        if (target == null || code == null || code.isBlank()) {
            return false;
        }
        String key = purposeKey(purpose, target);
        String expectedInput = code.trim();
        AtomicBoolean consumed = new AtomicBoolean(false);
        regCodes.computeIfPresent(key, (k, entry) -> {
            if (entry.isExpired()) {
                return null;
            }
            if (entry.value().equals(expectedInput)) {
                consumed.set(true);
                return null;
            }
            return entry;
        });
        return consumed.get();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isLoginLocked(String accountKey) {
        return getLoginLockRemainingSeconds(accountKey) > 0;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long getLoginLockRemainingSeconds(String accountKey) {
        String key = normalize(accountKey);
        Instant exp = loginLocks.get(key);
        if (exp == null) {
            return 0L;
        }
        long remaining = Duration.between(Instant.now(), exp).getSeconds();
        if (remaining <= 0) {
            loginLocks.remove(key);
            return 0L;
        }
        return remaining;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int recordLoginFailure(String accountKey, int maxFailures, Duration windowTtl, Duration lockTtl) {
        String key = normalize(accountKey);
        Instant now = Instant.now();
        ExpiringValue<AtomicInteger> entry = loginFails.compute(key, (k, existing) -> {
            if (existing == null || existing.isExpired()) {
                return new ExpiringValue<>(new AtomicInteger(1), now.plus(windowTtl));
            }
            existing.value().incrementAndGet();
            return existing;
        });
        int count = entry.value().get();
        if (count >= maxFailures) {
            loginLocks.put(key, now.plus(lockTtl));
        }
        return count;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void clearLoginFailures(String accountKey) {
        String key = normalize(accountKey);
        loginFails.remove(key);
        loginLocks.remove(key);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long incrementRateCounter(String key, Duration ttl) {
        pruneIfNeeded();
        Instant now = Instant.now();
        ExpiringValue<AtomicLong> counter = rateCounters.compute(key, (k, existing) -> {
            if (existing == null || existing.isExpired()) {
                return new ExpiringValue<>(new AtomicLong(1L), now.plus(ttl));
            }
            existing.value().incrementAndGet();
            return existing;
        });
        return counter.value().get();
    }

    /**
     * 当内存缓存体积达到阈值时惰性清理过期条目，防止长期运行导致内存泄漏。
     */
    private void pruneIfNeeded() {
        Instant now = Instant.now();
        if (tokens.size() > AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            tokens.entrySet().removeIf(e -> e.getValue().isExpired());
        }
        if (regCodes.size() > AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            regCodes.entrySet().removeIf(e -> e.getValue().isExpired());
        }
        if (regCooldowns.size() > AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            regCooldowns.entrySet().removeIf(e -> !e.getValue().isAfter(now));
        }
        if (regLocks.size() > AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            regLocks.entrySet().removeIf(e -> e.getValue().isExpired());
        }
        if (loginFails.size() > AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            loginFails.entrySet().removeIf(e -> e.getValue().isExpired());
        }
        if (loginLocks.size() > AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            loginLocks.entrySet().removeIf(e -> !e.getValue().isAfter(now));
        }
        if (rateCounters.size() > AuthConstant.IN_MEMORY_CLEANUP_THRESHOLD) {
            rateCounters.entrySet().removeIf(e -> e.getValue().isExpired());
        }
    }

    /**
     * 拼接带用途与标准化目标的复合键。
     *
     * @param purpose 用途标识
     * @param target  目标账号或邮箱
     * @return 复合键字符串
     */
    private String purposeKey(String purpose, String target) {
        return normalize(purpose) + ":" + normalize(target);
    }

    /**
     * 标准化键值文本（去空白并转小写）。
     *
     * @param value 原始字符串
     * @return 标准化字符串
     */
    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
