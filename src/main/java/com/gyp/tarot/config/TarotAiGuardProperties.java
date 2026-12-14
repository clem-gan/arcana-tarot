package com.gyp.tarot.config;

import com.gyp.tarot.enums.AiGuardConstant;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 解牌接口隐匿保护、单次调用凭证、限流及异常 Token 消耗邮件告警配置。
 */
@ConfigurationProperties(prefix = AiGuardConstant.CONFIG_PREFIX_AI_GUARD)
public class TarotAiGuardProperties {

    /**
     * 是否开启 AI 安全防护开关。
     */
    private boolean enabled = true;

    /**
     * 是否隐藏旧版显式 AI 接口路径（开启后返回 404）。
     */
    private boolean hideLegacyPaths = true;

    /**
     * 是否要求隐匿网关校验一次性调用凭证 {@code X-Oracle-Ticket}。
     */
    private boolean requireTicket = true;

    /**
     * 一次性调用凭证有效期（秒）。
     */
    private long ticketTtlSeconds = 60;

    /**
     * 单用户每分钟最大 AI 调用次数。
     */
    private int userCallsPerMinute = 5;

    /**
     * 单用户每小时最大 AI 调用次数。
     */
    private int userCallsPerHour = 30;

    /**
     * 全站每分钟最大 AI 调用次数。
     */
    private int globalCallsPerMinute = 20;

    /**
     * 触发高频调用告警邮件的全站每分钟阈值。
     */
    private int alertCallsPerMinute = 10;

    /**
     * 单次调用触发 Token 突增告警的阈值。
     */
    private int alertSingleCallTokens = 4000;

    /**
     * 10 分钟窗口内累计 Token 告警阈值。
     */
    private int alertTokensPer10Min = 20000;

    /**
     * 单日累计 Token 告警阈值。
     */
    private int alertDailyTokens = 100000;

    /**
     * 同类安全告警邮件的最小发送间隔（分钟）。
     */
    private long alertCooldownMinutes = 15;

    /**
     * 接收安全告警邮件的邮箱地址（由环境变量 {@code AI_GUARD_ALERT_EMAIL} 注入）。
     */
    private String alertEmail = "";

    /**
     * 单用户每分钟允许签发一次性 AI 凭证的最大次数。
     */
    private int ticketCallsPerMinute = 15;

    /**
     * 是否信任反向代理传入的 {@code X-Forwarded-For} / {@code X-Real-IP} 请求头。
     */
    private boolean trustProxyHeaders = false;

    /**
     * 获取防护总开关状态。
     *
     * @return 是否开启防护
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 设置防护总开关状态。
     *
     * @param enabled 是否开启防护
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 获取是否隐藏旧显式接口路径。
     *
     * @return 是否隐藏旧路径
     */
    public boolean isHideLegacyPaths() {
        return hideLegacyPaths;
    }

    /**
     * 设置是否隐藏旧显式接口路径。
     *
     * @param hideLegacyPaths 是否隐藏旧路径
     */
    public void setHideLegacyPaths(boolean hideLegacyPaths) {
        this.hideLegacyPaths = hideLegacyPaths;
    }

    /**
     * 获取是否启用单次调用凭证校验。
     *
     * @return 是否要求凭证
     */
    public boolean isRequireTicket() {
        return requireTicket;
    }

    /**
     * 设置是否启用单次调用凭证校验。
     *
     * @param requireTicket 是否要求凭证
     */
    public void setRequireTicket(boolean requireTicket) {
        this.requireTicket = requireTicket;
    }

    /**
     * 获取一次性凭证有效期（秒）。
     *
     * @return 有效秒数
     */
    public long getTicketTtlSeconds() {
        return ticketTtlSeconds;
    }

    /**
     * 设置一次性凭证有效期（秒）。
     *
     * @param ticketTtlSeconds 有效秒数
     */
    public void setTicketTtlSeconds(long ticketTtlSeconds) {
        this.ticketTtlSeconds = ticketTtlSeconds;
    }

    /**
     * 获取单用户每分钟允许调用次数。
     *
     * @return 每分钟限额
     */
    public int getUserCallsPerMinute() {
        return userCallsPerMinute;
    }

    /**
     * 设置单用户每分钟允许调用次数。
     *
     * @param userCallsPerMinute 每分钟限额
     */
    public void setUserCallsPerMinute(int userCallsPerMinute) {
        this.userCallsPerMinute = userCallsPerMinute;
    }

    /**
     * 获取单用户每小时允许调用次数。
     *
     * @return 每小时限额
     */
    public int getUserCallsPerHour() {
        return userCallsPerHour;
    }

    /**
     * 设置单用户每小时允许调用次数。
     *
     * @param userCallsPerHour 每小时限额
     */
    public void setUserCallsPerHour(int userCallsPerHour) {
        this.userCallsPerHour = userCallsPerHour;
    }

    /**
     * 获取全站每分钟允许调用次数。
     *
     * @return 全站每分钟限额
     */
    public int getGlobalCallsPerMinute() {
        return globalCallsPerMinute;
    }

    /**
     * 设置全站每分钟允许调用次数。
     *
     * @param globalCallsPerMinute 全站每分钟限额
     */
    public void setGlobalCallsPerMinute(int globalCallsPerMinute) {
        this.globalCallsPerMinute = globalCallsPerMinute;
    }

    /**
     * 获取高频告警阈值（次/分）。
     *
     * @return 告警次数阈值
     */
    public int getAlertCallsPerMinute() {
        return alertCallsPerMinute;
    }

    /**
     * 设置高频告警阈值（次/分）。
     *
     * @param alertCallsPerMinute 告警次数阈值
     */
    public void setAlertCallsPerMinute(int alertCallsPerMinute) {
        this.alertCallsPerMinute = alertCallsPerMinute;
    }

    /**
     * 获取单次调用 Token 告警阈值。
     *
     * @return 单次 Token 阈值
     */
    public int getAlertSingleCallTokens() {
        return alertSingleCallTokens;
    }

    /**
     * 设置单次调用 Token 告警阈值。
     *
     * @param alertSingleCallTokens 单次 Token 阈值
     */
    public void setAlertSingleCallTokens(int alertSingleCallTokens) {
        this.alertSingleCallTokens = alertSingleCallTokens;
    }

    /**
     * 获取 10 分钟窗口 Token 告警阈值。
     *
     * @return 10 分钟累计 Token 阈值
     */
    public int getAlertTokensPer10Min() {
        return alertTokensPer10Min;
    }

    /**
     * 设置 10 分钟窗口 Token 告警阈值。
     *
     * @param alertTokensPer10Min 10 分钟累计 Token 阈值
     */
    public void setAlertTokensPer10Min(int alertTokensPer10Min) {
        this.alertTokensPer10Min = alertTokensPer10Min;
    }

    /**
     * 获取单日累计 Token 告警阈值。
     *
     * @return 单日 Token 阈值
     */
    public int getAlertDailyTokens() {
        return alertDailyTokens;
    }

    /**
     * 设置单日累计 Token 告警阈值。
     *
     * @param alertDailyTokens 单日 Token 阈值
     */
    public void setAlertDailyTokens(int alertDailyTokens) {
        this.alertDailyTokens = alertDailyTokens;
    }

    /**
     * 获取同类告警邮件冷却时间（分钟）。
     *
     * @return 冷却分钟数
     */
    public long getAlertCooldownMinutes() {
        return alertCooldownMinutes;
    }

    /**
     * 设置同类告警邮件冷却时间（分钟）。
     *
     * @param alertCooldownMinutes 冷却分钟数
     */
    public void setAlertCooldownMinutes(long alertCooldownMinutes) {
        this.alertCooldownMinutes = alertCooldownMinutes;
    }

    /**
     * 获取接收安全告警邮件的邮箱地址。
     *
     * @return 告警接收邮箱
     */
    public String getAlertEmail() {
        return alertEmail;
    }

    /**
     * 设置接收安全告警邮件的邮箱地址。
     *
     * @param alertEmail 告警接收邮箱
     */
    public void setAlertEmail(String alertEmail) {
        this.alertEmail = alertEmail;
    }

    /**
     * 获取单用户每分钟允许签发一次性凭证次数。
     *
     * @return 每分钟凭证签发限额
     */
    public int getTicketCallsPerMinute() {
        return ticketCallsPerMinute;
    }

    /**
     * 设置单用户每分钟允许签发一次性凭证次数。
     *
     * @param ticketCallsPerMinute 每分钟凭证签发限额
     */
    public void setTicketCallsPerMinute(int ticketCallsPerMinute) {
        this.ticketCallsPerMinute = ticketCallsPerMinute;
    }

    /**
     * 获取是否信任反向代理请求头。
     *
     * @return 是否信任代理头
     */
    public boolean isTrustProxyHeaders() {
        return trustProxyHeaders;
    }

    /**
     * 设置是否信任反向代理请求头。
     *
     * @param trustProxyHeaders 是否信任代理头
     */
    public void setTrustProxyHeaders(boolean trustProxyHeaders) {
        this.trustProxyHeaders = trustProxyHeaders;
    }
}
