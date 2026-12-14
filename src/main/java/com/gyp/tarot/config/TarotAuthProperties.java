package com.gyp.tarot.config;

import com.gyp.tarot.enums.AuthConstant;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 基于 Redis 的用户认证与注册安全配置属性类，绑定 {@code tarot.auth.*}。
 */
@ConfigurationProperties(prefix = AuthConstant.CONFIG_PREFIX_AUTH)
public class TarotAuthProperties {

    /**
     * 认证会话存储后端类型（redis / memory）。
     */
    private String storeType = AuthConstant.STORE_TYPE_REDIS;

    /**
     * 登录令牌有效期（小时）。
     */
    private long tokenTtlHours = 24;

    /**
     * 是否在请求认证接口时启用滑动续期。
     */
    private boolean slidingTtl = true;

    /**
     * 注册时是否强制要求填写验证码。
     */
    private boolean requireRegisterCode = false;

    /**
     * 是否在响应中回显调试验证码（生产环境应关闭）。
     */
    private boolean exposeDevCode = true;

    /**
     * 注册与邮箱验证码有效时间（分钟）。
     */
    private long registerCodeTtlMinutes = 5;

    /**
     * 同一账号/邮箱发送验证码的冷却时间（秒）。
     */
    private long registerCodeCooldownSeconds = 60;

    /**
     * 允许连续登录失败的最大次数。
     */
    private int maxLoginFailures = 5;

    /**
     * 达到最大失败次数后的账号锁定时间（分钟）。
     */
    private long loginLockMinutes = 15;

    /**
     * 单 IP 每小时允许发送邮箱验证码的最大次数。
     */
    private int emailCodeIpLimitPerHour = 10;

    /**
     * 全站每小时允许发送邮箱验证码的最大次数。
     */
    private int emailCodeGlobalLimitPerHour = 100;

    /**
     * 单 IP 每小时允许提交注册的最大次数。
     */
    private int registerIpLimitPerHour = 10;

    /**
     * 额外禁止注册或作为昵称使用的保留词列表。
     */
    private List<String> reservedNames = List.of();

    /**
     * 获取认证存储类型。
     *
     * @return 存储类型
     */
    public String getStoreType() {
        return storeType;
    }

    /**
     * 设置认证存储类型。
     *
     * @param storeType 存储类型
     */
    public void setStoreType(String storeType) {
        this.storeType = storeType;
    }

    /**
     * 获取令牌有效期小时数。
     *
     * @return 有效小时数
     */
    public long getTokenTtlHours() {
        return tokenTtlHours;
    }

    /**
     * 设置令牌有效期小时数。
     *
     * @param tokenTtlHours 有效小时数
     */
    public void setTokenTtlHours(long tokenTtlHours) {
        this.tokenTtlHours = tokenTtlHours;
    }

    /**
     * 获取是否开启令牌滑动续期。
     *
     * @return 是否开启滑动续期
     */
    public boolean isSlidingTtl() {
        return slidingTtl;
    }

    /**
     * 设置是否开启令牌滑动续期。
     *
     * @param slidingTtl 是否开启滑动续期
     */
    public void setSlidingTtl(boolean slidingTtl) {
        this.slidingTtl = slidingTtl;
    }

    /**
     * 获取是否强制校验注册验证码。
     *
     * @return 是否必传验证码
     */
    public boolean isRequireRegisterCode() {
        return requireRegisterCode;
    }

    /**
     * 设置是否强制校验注册验证码。
     *
     * @param requireRegisterCode 是否必传验证码
     */
    public void setRequireRegisterCode(boolean requireRegisterCode) {
        this.requireRegisterCode = requireRegisterCode;
    }

    /**
     * 获取是否暴露开发调试验证码。
     *
     * @return 是否暴露调试验证码
     */
    public boolean isExposeDevCode() {
        return exposeDevCode;
    }

    /**
     * 设置是否暴露开发调试验证码。
     *
     * @param exposeDevCode 是否暴露调试验证码
     */
    public void setExposeDevCode(boolean exposeDevCode) {
        this.exposeDevCode = exposeDevCode;
    }

    /**
     * 获取验证码有效期（分钟）。
     *
     * @return 有效分钟数
     */
    public long getRegisterCodeTtlMinutes() {
        return registerCodeTtlMinutes;
    }

    /**
     * 设置验证码有效期（分钟）。
     *
     * @param registerCodeTtlMinutes 有效分钟数
     */
    public void setRegisterCodeTtlMinutes(long registerCodeTtlMinutes) {
        this.registerCodeTtlMinutes = registerCodeTtlMinutes;
    }

    /**
     * 获取验证码重发冷却秒数。
     *
     * @return 冷却秒数
     */
    public long getRegisterCodeCooldownSeconds() {
        return registerCodeCooldownSeconds;
    }

    /**
     * 设置验证码重发冷却秒数。
     *
     * @param registerCodeCooldownSeconds 冷却秒数
     */
    public void setRegisterCodeCooldownSeconds(long registerCodeCooldownSeconds) {
        this.registerCodeCooldownSeconds = registerCodeCooldownSeconds;
    }

    /**
     * 获取登录防爆破最大失败次数。
     *
     * @return 最大失败次数
     */
    public int getMaxLoginFailures() {
        return maxLoginFailures;
    }

    /**
     * 设置登录防爆破最大失败次数。
     *
     * @param maxLoginFailures 最大失败次数
     */
    public void setMaxLoginFailures(int maxLoginFailures) {
        this.maxLoginFailures = maxLoginFailures;
    }

    /**
     * 获取登录锁定持续分钟数。
     *
     * @return 锁定分钟数
     */
    public long getLoginLockMinutes() {
        return loginLockMinutes;
    }

    /**
     * 设置登录锁定持续分钟数。
     *
     * @param loginLockMinutes 锁定分钟数
     */
    public void setLoginLockMinutes(long loginLockMinutes) {
        this.loginLockMinutes = loginLockMinutes;
    }

    /**
     * 获取单 IP 每小时允许发送验证码次数。
     *
     * @return 每小时单 IP 限额
     */
    public int getEmailCodeIpLimitPerHour() {
        return emailCodeIpLimitPerHour;
    }

    /**
     * 设置单 IP 每小时允许发送验证码次数。
     *
     * @param emailCodeIpLimitPerHour 每小时单 IP 限额
     */
    public void setEmailCodeIpLimitPerHour(int emailCodeIpLimitPerHour) {
        this.emailCodeIpLimitPerHour = emailCodeIpLimitPerHour;
    }

    /**
     * 获取全站每小时允许发送验证码次数。
     *
     * @return 每小时全站限额
     */
    public int getEmailCodeGlobalLimitPerHour() {
        return emailCodeGlobalLimitPerHour;
    }

    /**
     * 设置全站每小时允许发送验证码次数。
     *
     * @param emailCodeGlobalLimitPerHour 每小时全站限额
     */
    public void setEmailCodeGlobalLimitPerHour(int emailCodeGlobalLimitPerHour) {
        this.emailCodeGlobalLimitPerHour = emailCodeGlobalLimitPerHour;
    }

    /**
     * 获取单 IP 每小时允许注册次数。
     *
     * @return 每小时单 IP 注册限额
     */
    public int getRegisterIpLimitPerHour() {
        return registerIpLimitPerHour;
    }

    /**
     * 设置单 IP 每小时允许注册次数。
     *
     * @param registerIpLimitPerHour 每小时单 IP 注册限额
     */
    public void setRegisterIpLimitPerHour(int registerIpLimitPerHour) {
        this.registerIpLimitPerHour = registerIpLimitPerHour;
    }

    /**
     * 获取额外配置的保留用户名/昵称列表。
     *
     * @return 保留词列表
     */
    public List<String> getReservedNames() {
        return reservedNames;
    }

    /**
     * 设置额外配置的保留用户名/昵称列表。
     *
     * @param reservedNames 保留词列表
     */
    public void setReservedNames(List<String> reservedNames) {
        this.reservedNames = reservedNames == null ? List.of() : List.copyOf(reservedNames);
    }
}
