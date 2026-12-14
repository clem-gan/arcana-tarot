package com.gyp.tarot.enums;

/**
 * 反爬虫与黑名单防御处置动作枚举。
 */
public enum CrawlerAction {

    /**
     * 命中管理员或自动封禁黑名单后拦截。
     */
    BLOCKED_BLACKLIST,

    /**
     * 检测到爬虫特征、蜜罐探测或突发高频请求后拦截。
     */
    BLOCKED_CRAWLER,

    /**
     * 多次触发爬虫规则后自动将来源 IP 列入黑名单。
     */
    AUTO_BANNED
}
