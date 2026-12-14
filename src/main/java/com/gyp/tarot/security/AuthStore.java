package com.gyp.tarot.security;

import com.gyp.tarot.enums.EmailCodePurpose;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;

/**
 * 登录态令牌、注册分布式锁、分场景邮箱验证码及登录失败防爆破状态存储抽象接口。
 */
public interface AuthStore {

    /**
     * 保存用户登录令牌并关联用户活跃令牌集合。
     *
     * @param token 随机签发的 Bearer 令牌
     * @param user  已认证用户主体
     * @param ttl   令牌有效时长
     */
    void saveToken(String token, AuthenticatedUser user, Duration ttl);

    /**
     * 根据 Bearer 令牌查询当前已认证用户，并在需要时执行滑动续期。
     *
     * @param token            Bearer 令牌
     * @param slidingTtlOrNull 非空时按该时长重置过期时间
     * @return 匹配到的认证用户信息
     */
    Optional<AuthenticatedUser> getUserByToken(String token, Duration slidingTtlOrNull);

    /**
     * 注销并删除单个 Bearer 令牌。
     *
     * @param token 待注销的令牌
     */
    void revokeToken(String token);

    /**
     * 强制注销指定用户在全端的全部活跃令牌。
     *
     * @param userId 目标用户主键 ID
     */
    void revokeAllUserTokens(Long userId);

    /**
     * 尝试获取带持有者令牌的用户名粒度注册并发锁。
     *
     * @param username 注册用户名
     * @param ttl      锁超时时长
     * @return 抢占成功返回唯一锁令牌，否则返回 {@code null}
     */
    String tryAcquireRegisterLockToken(String username, Duration ttl);

    /**
     * 仅当持有令牌匹配时释放用户名注册并发锁。
     *
     * @param username  注册用户名
     * @param lockToken 抢占锁时返回的唯一令牌
     */
    void releaseRegisterLock(String username, String lockToken);

    /**
     * 尝试获取用户名粒度的注册并发分布式锁。
     *
     * @param username 注册用户名
     * @param ttl      锁超时时长
     * @return {@code true} 表示成功抢占锁
     */
    default boolean tryAcquireRegisterLock(String username, Duration ttl) {
        return tryAcquireRegisterLockToken(username, ttl) != null;
    }

    /**
     * 释放用户名注册并发锁。
     *
     * @param username 注册用户名
     */
    void releaseRegisterLock(String username);

    /**
     * 原子抢占指定用途与目标的发送冷却窗口。
     *
     * @param purpose     用途标识
     * @param target      目标邮箱或账号
     * @param cooldownTtl 冷却时长
     * @return {@code true} 表示当前不在冷却期并成功抢占窗口
     */
    boolean tryAcquireCodeCooldown(String purpose, String target, Duration cooldownTtl);

    /**
     * 释放指定用途与目标的发送冷却窗口（如邮件投递失败回滚时）。
     *
     * @param purpose 用途标识
     * @param target  目标邮箱或账号
     */
    void releaseCodeCooldown(String purpose, String target);

    /**
     * 判断指定用途及目标发送验证码是否处于冷却期内。
     *
     * @param purpose 用途标识（如 {@code register} / {@code login}）
     * @param target  目标邮箱或账号
     * @return {@code true} 表示仍在冷却中
     */
    boolean isCodeInCooldown(String purpose, String target);

    /**
     * 保存分用途验证码与冷却标记。
     *
     * @param purpose     用途标识
     * @param target      目标邮箱或账号
     * @param code        6 位验证码
     * @param codeTtl     验证码有效期
     * @param cooldownTtl 重发冷却时间
     */
    void saveCode(String purpose, String target, String code, Duration codeTtl, Duration cooldownTtl);

    /**
     * 校验并一次性消费指定用途的验证码。
     *
     * @param purpose 用途标识
     * @param target  目标邮箱或账号
     * @param code    用户提交的验证码
     * @return {@code true} 表示校验通过且已删除
     */
    boolean verifyAndConsumeCode(String purpose, String target, String code);

    /**
     * 判断注册用途验证码是否处于发送冷却期内。
     *
     * @param target 目标账号或邮箱
     * @return {@code true} 表示仍在冷却中
     */
    default boolean isRegisterCodeInCooldown(String target) {
        return isCodeInCooldown(EmailCodePurpose.REGISTER.name().toLowerCase(Locale.ROOT), target);
    }

    /**
     * 保存注册用途验证码及重发冷却标记。
     *
     * @param target      目标账号或邮箱
     * @param code        6 位验证码
     * @param codeTtl     验证码有效期
     * @param cooldownTtl 冷却时间
     */
    default void saveRegisterCode(String target, String code, Duration codeTtl, Duration cooldownTtl) {
        saveCode(EmailCodePurpose.REGISTER.name().toLowerCase(Locale.ROOT), target, code, codeTtl, cooldownTtl);
    }

    /**
     * 校验并一次性消费注册验证码。
     *
     * @param target 目标账号或邮箱
     * @param code   用户提交的验证码
     * @return {@code true} 表示校验通过
     */
    default boolean verifyAndConsumeRegisterCode(String target, String code) {
        return verifyAndConsumeCode(EmailCodePurpose.REGISTER.name().toLowerCase(Locale.ROOT), target, code);
    }

    /**
     * 判断账号当前是否因连续失败而被临时锁定。
     *
     * @param accountKey 标准化后的账号键
     * @return {@code true} 表示处于锁定状态
     */
    boolean isLoginLocked(String accountKey);

    /**
     * 查询登录锁定剩余秒数。
     *
     * @param accountKey 标准化后的账号键
     * @return 剩余锁定秒数，未锁定时返回 0
     */
    long getLoginLockRemainingSeconds(String accountKey);

    /**
     * 记录一次登录失败并在达到阈值时写入锁定状态。
     *
     * @param accountKey  标准化后的账号键
     * @param maxFailures 触发锁定的失败次数上限
     * @param windowTtl   失败计数时间窗口
     * @param lockTtl     触发锁定后的持续时长
     * @return 累计失败次数
     */
    int recordLoginFailure(String accountKey, int maxFailures, Duration windowTtl, Duration lockTtl);

    /**
     * 清除指定账号的登录失败计数与锁定状态。
     *
     * @param accountKey 标准化后的账号键
     */
    void clearLoginFailures(String accountKey);

    /**
     * 递增指定限流窗口计数并在首次创建时设置过期时间。
     *
     * @param key 限流桶键
     * @param ttl 窗口有效时长
     * @return 递增后的当前计数值
     */
    long incrementRateCounter(String key, Duration ttl);
}
