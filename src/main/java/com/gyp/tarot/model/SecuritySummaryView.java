package com.gyp.tarot.model;

/**
 * 管理后台反爬虫与黑名单统计摘要视图。
 *
 * @param activeIpBans      当前生效中的 IP 黑名单数
 * @param activeDeviceBans  当前生效中的设备黑名单数
 * @param todayCrawlerBlocks 今日反爬虫与黑名单总拦截次数
 * @param totalAutoBans     累计系统自动封禁次数
 */
public record SecuritySummaryView(
        long activeIpBans,
        long activeDeviceBans,
        long todayCrawlerBlocks,
        long totalAutoBans
) {
}
