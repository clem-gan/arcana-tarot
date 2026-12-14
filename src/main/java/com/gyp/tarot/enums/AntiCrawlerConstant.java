package com.gyp.tarot.enums;

import java.util.Set;

/**
 * 反爬虫检测规则、黑名单存储表名、错误提示与处置原因集中常量枚举。
 */
public enum AntiCrawlerConstant {

    /**
     * 拦截提示：命中 IP 或设备黑名单。
     */
    ERROR_BLACKLISTED("访问受限：当前 IP 或设备已被列入黑名单"),

    /**
     * 拦截提示：命中自动化爬虫或扫描行为。
     */
    ERROR_CRAWLER_BLOCKED("检测到异常自动化爬虫或高频扫描行为，请求已被拦截"),

    /**
     * 参数校验提示：黑名单目标类型不合法。
     */
    ERROR_INVALID_TARGET_TYPE("拉黑类型仅支持 IP 或 DEVICE"),

    /**
     * 参数校验提示：拉黑目标为空。
     */
    ERROR_TARGET_VALUE_BLANK("拉黑目标 IP 或设备标识不能为空"),

    /**
     * 参数校验提示：拉黑目标超长。
     */
    ERROR_TARGET_VALUE_TOO_LONG("拉黑目标长度不能超过 128 位"),

    /**
     * 安全限制提示：管理员禁止拉黑自己当前使用的 IP 或设备。
     */
    ERROR_CANNOT_BLACKLIST_SELF("不能拉黑当前管理员正在使用的 IP 或设备"),

    /**
     * 查询提示：黑名单记录不存在。
     */
    ERROR_BLACKLIST_NOT_FOUND("黑名单记录不存在"),

    /**
     * 拦截原因：命中 IP 黑名单。
     */
    REASON_BLACKLIST_IP("命中 IP 黑名单：%s"),

    /**
     * 拦截原因：命中设备黑名单。
     */
    REASON_BLACKLIST_DEVICE("命中设备黑名单：%s"),

    /**
     * 拦截原因：空 User-Agent 请求。
     */
    REASON_EMPTY_UA("缺少 User-Agent 请求头，疑似自动化脚本请求"),

    /**
     * 拦截原因：命中可疑爬虫 User-Agent 特征。
     */
    REASON_SUSPICIOUS_UA("命中爬虫或扫描器 User-Agent 特征：%s"),

    /**
     * 拦截原因：探测后台或敏感文件蜜罐路径。
     */
    REASON_HONEYPOT_PROBE("探测敏感蜜罐路径：%s"),

    /**
     * 拦截原因：10 秒内突发高频请求。
     */
    REASON_BURST_10S("10 秒内并发请求过高（%d 次）"),

    /**
     * 拦截原因：1 分钟内突发高频请求。
     */
    REASON_BURST_1M("1 分钟内请求频次过高（%d 次）"),

    /**
     * 自动拉黑原因模板。
     */
    REASON_AUTO_BAN_CRAWLER("多次触发反爬虫规则，系统自动临时封禁：%s"),

    /**
     * 管理员手动拉黑默认原因。
     */
    REASON_ADMIN_MANUAL("管理员手动拉黑");

    /**
     * 反爬虫配置属性前缀。
     */
    public static final String CONFIG_PREFIX_ANTI_CRAWLER = "tarot.anti-crawler";

    /**
     * 数据库表名：IP/设备安全黑名单表。
     */
    public static final String TABLE_SECURITY_BLACKLIST = "security_blacklist";

    /**
     * 数据库表名：爬虫检测审计日志表。
     */
    public static final String TABLE_CRAWLER_DETECTION_LOGS = "crawler_detection_logs";

    /**
     * 黑名单来源标识：管理员手动加入。
     */
    public static final String SOURCE_ADMIN = "ADMIN";

    /**
     * 黑名单来源标识：反爬虫引擎自动封禁。
     */
    public static final String SOURCE_AUTO_CRAWLER = "AUTO_CRAWLER";

    /**
     * Redis 键前缀：10 秒突发请求计数桶。
     */
    public static final String REDIS_RATE_10S_PREFIX = "tarot:crawler:r10s:";

    /**
     * Redis 键前缀：1 分钟请求计数桶。
     */
    public static final String REDIS_RATE_1M_PREFIX = "tarot:crawler:r1m:";

    /**
     * Redis 键前缀：10 分钟异常违规计分桶。
     */
    public static final String REDIS_STRIKE_PREFIX = "tarot:crawler:strike:";

    /**
     * 服务端派生设备指纹前缀。
     */
    public static final String DEVICE_FP_PREFIX = "fp_";

    /**
     * 黑名单目标字段最大长度。
     */
    public static final int TARGET_VALUE_MAX_LEN = 128;

    /**
     * 常见爬虫、无头浏览器、HTTP 客户端与漏洞扫描器 User-Agent 小写特征集合。
     */
    public static final Set<String> SUSPICIOUS_UA_SIGNATURES = Set.of(
            "scrapy",
            "python-requests",
            "python-urllib",
            "aiohttp",
            "httpx",
            "go-http-client",
            "java/",
            "apache-httpclient",
            "okhttp",
            "wget",
            "curl/",
            "sqlmap",
            "nikto",
            "nmap",
            "masscan",
            "dirbuster",
            "gobuster",
            "wpscan",
            "phantomjs",
            "headlesschrome",
            "selenium",
            "playwright",
            "puppeteer",
            "bytespider",
            "semrushbot",
            "ahrefsbot",
            "dotbot",
            "mj12bot",
            "petalbot",
            "gptbot",
            "ccbot",
            "claudebot"
    );

    /**
     * 常见的扫描器敏感蜜罐路径前缀集合。
     */
    public static final Set<String> HONEYPOT_PATH_PREFIXES = Set.of(
            "/.env",
            "/.git",
            "/wp-login.php",
            "/wp-admin",
            "/phpmyadmin",
            "/xmlrpc.php",
            "/actuator",
            "/cgi-bin",
            "/solr"
    );

    private final String value;

    /**
     * 构造反爬虫常量枚举项。
     *
     * @param value 常量文本值
     */
    AntiCrawlerConstant(String value) {
        this.value = value;
    }

    /**
     * 获取枚举项对应的字符串常量值。
     *
     * @return 字符串常量值
     */
    public String getValue() {
        return value;
    }
}
