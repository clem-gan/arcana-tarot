package com.gyp.tarot.security;

import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.enums.UserRole;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Redis（{@link StringRedisTemplate}）的认证状态存储实现，支撑令牌会话、
 * 注册分布式锁、验证码冷却及登录防爆破锁定。
 */
@Component
@ConditionalOnProperty(
        name = AuthConstant.PROP_AUTH_STORE_TYPE,
        havingValue = AuthConstant.STORE_TYPE_REDIS,
        matchIfMissing = true
)
public class RedisAuthStore implements AuthStore {

    /**
     * Redis 原子校验并消费验证码脚本。
     */
    private static final DefaultRedisScript<Long> VERIFY_AND_CONSUME_CODE_SCRIPT = new DefaultRedisScript<>(
            AuthConstant.VERIFY_AND_CONSUME_CODE_LUA,
            Long.class
    );

    /**
     * Redis 原子校验持有者并释放锁脚本。
     */
    private static final DefaultRedisScript<Long> RELEASE_LOCK_SCRIPT = new DefaultRedisScript<>(
            AuthConstant.RELEASE_LOCK_LUA,
            Long.class
    );

    /**
     * Spring Redis 字符串操作模板。
     */
    private final StringRedisTemplate redisTemplate;

    /**
     * 构造基于 Redis 的认证存储组件。
     *
     * @param redisTemplate Redis 字符串操作模板
     */
    public RedisAuthStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveToken(String token, AuthenticatedUser user, Duration ttl) {
        String tokenKey = AuthConstant.REDIS_TOKEN_PREFIX + token;
        String userTokensKey = AuthConstant.REDIS_USER_TOKENS_PREFIX + user.userId();
        String payload = user.userId() + AuthConstant.PAYLOAD_DELIM + user.username()
                + AuthConstant.PAYLOAD_DELIM + user.role().name();
        redisTemplate.opsForValue().set(tokenKey, payload, ttl);
        redisTemplate.opsForSet().add(userTokensKey, token);
        redisTemplate.expire(userTokensKey, ttl);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Optional<AuthenticatedUser> getUserByToken(String token, Duration slidingTtlOrNull) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String tokenKey = AuthConstant.REDIS_TOKEN_PREFIX + token;
        String payload = redisTemplate.opsForValue().get(tokenKey);
        if (payload == null || payload.isBlank()) {
            return Optional.empty();
        }
        AuthenticatedUser user = deserialize(payload);
        if (user == null) {
            return Optional.empty();
        }
        if (slidingTtlOrNull != null && !slidingTtlOrNull.isZero() && !slidingTtlOrNull.isNegative()) {
            redisTemplate.expire(tokenKey, slidingTtlOrNull);
            redisTemplate.expire(AuthConstant.REDIS_USER_TOKENS_PREFIX + user.userId(), slidingTtlOrNull);
        }
        return Optional.of(user);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void revokeToken(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        String tokenKey = AuthConstant.REDIS_TOKEN_PREFIX + token;
        String payload = redisTemplate.opsForValue().get(tokenKey);
        redisTemplate.delete(tokenKey);
        if (payload != null) {
            AuthenticatedUser user = deserialize(payload);
            if (user != null) {
                redisTemplate.opsForSet().remove(AuthConstant.REDIS_USER_TOKENS_PREFIX + user.userId(), token);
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
        String userTokensKey = AuthConstant.REDIS_USER_TOKENS_PREFIX + userId;
        Set<String> tokens = redisTemplate.opsForSet().members(userTokensKey);
        if (tokens != null && !tokens.isEmpty()) {
            for (String token : tokens) {
                redisTemplate.delete(AuthConstant.REDIS_TOKEN_PREFIX + token);
            }
        }
        redisTemplate.delete(userTokensKey);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String tryAcquireRegisterLockToken(String username, Duration ttl) {
        String lockToken = UUID.randomUUID().toString();
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(AuthConstant.REDIS_REG_LOCK_PREFIX + normalize(username), lockToken, ttl);
        return Boolean.TRUE.equals(acquired) ? lockToken : null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void releaseRegisterLock(String username, String lockToken) {
        if (lockToken == null || lockToken.isBlank()) {
            return;
        }
        redisTemplate.execute(
                RELEASE_LOCK_SCRIPT,
                List.of(AuthConstant.REDIS_REG_LOCK_PREFIX + normalize(username)),
                lockToken
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void releaseRegisterLock(String username) {
        redisTemplate.delete(AuthConstant.REDIS_REG_LOCK_PREFIX + normalize(username));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean tryAcquireCodeCooldown(String purpose, String target, Duration cooldownTtl) {
        if (cooldownTtl == null || cooldownTtl.isZero() || cooldownTtl.isNegative()) {
            return true;
        }
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
                AuthConstant.REDIS_EMAIL_COOLDOWN_PREFIX + purposeKey(purpose, target),
                AuthConstant.FLAG_ONE,
                cooldownTtl
        );
        return Boolean.TRUE.equals(acquired);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void releaseCodeCooldown(String purpose, String target) {
        redisTemplate.delete(AuthConstant.REDIS_EMAIL_COOLDOWN_PREFIX + purposeKey(purpose, target));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isCodeInCooldown(String purpose, String target) {
        return Boolean.TRUE.equals(
                redisTemplate.hasKey(AuthConstant.REDIS_EMAIL_COOLDOWN_PREFIX + purposeKey(purpose, target))
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveCode(String purpose, String target, String code, Duration codeTtl, Duration cooldownTtl) {
        String key = purposeKey(purpose, target);
        redisTemplate.opsForValue().set(AuthConstant.REDIS_EMAIL_CODE_PREFIX + key, code, codeTtl);
        if (cooldownTtl != null && !cooldownTtl.isZero() && !cooldownTtl.isNegative()) {
            redisTemplate.opsForValue().set(AuthConstant.REDIS_EMAIL_COOLDOWN_PREFIX + key, AuthConstant.FLAG_ONE, cooldownTtl);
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
        String key = AuthConstant.REDIS_EMAIL_CODE_PREFIX + purposeKey(purpose, target);
        Long deleted = redisTemplate.execute(VERIFY_AND_CONSUME_CODE_SCRIPT, List.of(key), code.trim());
        return deleted != null && deleted > 0;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isLoginLocked(String accountKey) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(AuthConstant.REDIS_LOGIN_LOCK_PREFIX + normalize(accountKey)));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long getLoginLockRemainingSeconds(String accountKey) {
        Long ttl = redisTemplate.getExpire(AuthConstant.REDIS_LOGIN_LOCK_PREFIX + normalize(accountKey), TimeUnit.SECONDS);
        return ttl != null && ttl > 0 ? ttl : 0L;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int recordLoginFailure(String accountKey, int maxFailures, Duration windowTtl, Duration lockTtl) {
        String norm = normalize(accountKey);
        String failKey = AuthConstant.REDIS_LOGIN_FAIL_PREFIX + norm;
        Long countVal = redisTemplate.opsForValue().increment(failKey);
        int count = countVal != null ? countVal.intValue() : 1;
        if (count == 1) {
            redisTemplate.expire(failKey, windowTtl);
        }
        if (count >= maxFailures) {
            redisTemplate.opsForValue().set(AuthConstant.REDIS_LOGIN_LOCK_PREFIX + norm, AuthConstant.FLAG_ONE, lockTtl);
        }
        return count;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void clearLoginFailures(String accountKey) {
        String norm = normalize(accountKey);
        redisTemplate.delete(AuthConstant.REDIS_LOGIN_FAIL_PREFIX + norm);
        redisTemplate.delete(AuthConstant.REDIS_LOGIN_LOCK_PREFIX + norm);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long incrementRateCounter(String key, Duration ttl) {
        Long count = redisTemplate.opsForValue().increment(AuthConstant.REDIS_RATE_PREFIX + key);
        if (count != null && count == 1L) {
            redisTemplate.expire(AuthConstant.REDIS_RATE_PREFIX + key, ttl);
        }
        return count != null ? count : 1L;
    }

    /**
     * 反序列化 Redis 中存储的用户令牌载荷文本。
     *
     * @param payload 以 {@code |} 分隔的载荷文本
     * @return 解析后的认证用户对象，格式无效时返回 {@code null}
     */
    private AuthenticatedUser deserialize(String payload) {
        String[] parts = payload.split(AuthConstant.PAYLOAD_SPLIT_REGEX, 3);
        if (parts.length != 3) {
            return null;
        }
        try {
            return new AuthenticatedUser(
                    Long.parseLong(parts[0]),
                    parts[1],
                    UserRole.valueOf(parts[2])
            );
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /**
     * 拼接带用途与标准化目标的复合键。
     *
     * @param purpose 用途标识
     * @param target  目标账号或邮箱
     * @return 复合键文本
     */
    private String purposeKey(String purpose, String target) {
        return normalize(purpose) + ":" + normalize(target);
    }

    /**
     * 标准化键值文本（去空白并转小写）。
     *
     * @param value 原始文本
     * @return 标准化文本
     */
    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
