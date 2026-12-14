package com.gyp.tarot.config;

import com.gyp.tarot.enums.AntiCrawlerConstant;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 反爬虫检测、请求频控与自动拉黑配置属性类，绑定 {@code tarot.anti-crawler.*}。
 */
@ConfigurationProperties(prefix = AntiCrawlerConstant.CONFIG_PREFIX_ANTI_CRAWLER)
public class TarotAntiCrawlerProperties {

    /**
     * 是否开启反爬虫与黑名单拦截过滤器。
     */
    private boolean enabled = true;

    /**
     * 是否拦截缺少 User-Agent 请求头的访问。
     */
    private boolean blockEmptyUserAgent = true;

    /**
     * 是否拦截已知爬虫、扫描器及无头浏览器 User-Agent 特征。
     */
    private boolean blockSuspiciousUa = true;

    /**
     * 单 IP 或单设备每 10 秒允许的最大请求次数。
     */
    private int maxRequestsPer10Seconds = 25;

    /**
     * 单 IP 或单设备每分钟允许的最大请求次数。
     */
    private int maxRequestsPerMinute = 90;

    /**
     * 10 分钟内累计触发反爬虫拦截达到该次数后自动将 IP 加入临时黑名单。
     */
    private int autoBanThreshold = 3;

    /**
     * 自动触发黑名单封禁的默认时长（分钟）。
     */
    private long autoBanMinutes = 60;

    /**
     * 获取是否开启反爬虫防护。
     *
     * @return 是否开启防护
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 设置是否开启反爬虫防护。
     *
     * @param enabled 是否开启防护
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 获取是否拦截空 User-Agent 请求。
     *
     * @return 是否拦截空 User-Agent
     */
    public boolean isBlockEmptyUserAgent() {
        return blockEmptyUserAgent;
    }

    /**
     * 设置是否拦截空 User-Agent 请求。
     *
     * @param blockEmptyUserAgent 是否拦截空 User-Agent
     */
    public void setBlockEmptyUserAgent(boolean blockEmptyUserAgent) {
        this.blockEmptyUserAgent = blockEmptyUserAgent;
    }

    /**
     * 获取是否拦截可疑爬虫 User-Agent。
     *
     * @return 是否拦截可疑 User-Agent
     */
    public boolean isBlockSuspiciousUa() {
        return blockSuspiciousUa;
    }

    /**
     * 设置是否拦截可疑爬虫 User-Agent。
     *
     * @param blockSuspiciousUa 是否拦截可疑 User-Agent
     */
    public void setBlockSuspiciousUa(boolean blockSuspiciousUa) {
        this.blockSuspiciousUa = blockSuspiciousUa;
    }

    /**
     * 获取 10 秒突发请求上限。
     *
     * @return 10 秒最大请求数
     */
    public int getMaxRequestsPer10Seconds() {
        return maxRequestsPer10Seconds;
    }

    /**
     * 设置 10 秒突发请求上限。
     *
     * @param maxRequestsPer10Seconds 10 秒最大请求数
     */
    public void setMaxRequestsPer10Seconds(int maxRequestsPer10Seconds) {
        this.maxRequestsPer10Seconds = maxRequestsPer10Seconds;
    }

    /**
     * 获取 1 分钟请求上限。
     *
     * @return 1 分钟最大请求数
     */
    public int getMaxRequestsPerMinute() {
        return maxRequestsPerMinute;
    }

    /**
     * 设置 1 分钟请求上限。
     *
     * @param maxRequestsPerMinute 1 分钟最大请求数
     */
    public void setMaxRequestsPerMinute(int maxRequestsPerMinute) {
        this.maxRequestsPerMinute = maxRequestsPerMinute;
    }

    /**
     * 获取自动拉黑违规次数阈值。
     *
     * @return 自动拉黑阈值
     */
    public int getAutoBanThreshold() {
        return autoBanThreshold;
    }

    /**
     * 设置自动拉黑违规次数阈值。
     *
     * @param autoBanThreshold 自动拉黑阈值
     */
    public void setAutoBanThreshold(int autoBanThreshold) {
        this.autoBanThreshold = autoBanThreshold;
    }

    /**
     * 获取自动拉黑时长（分钟）。
     *
     * @return 自动拉黑分钟数
     */
    public long getAutoBanMinutes() {
        return autoBanMinutes;
    }

    /**
     * 设置自动拉黑时长（分钟）。
     *
     * @param autoBanMinutes 自动拉黑分钟数
     */
    public void setAutoBanMinutes(long autoBanMinutes) {
        this.autoBanMinutes = autoBanMinutes;
    }
}
