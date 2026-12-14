package com.gyp.tarot.enums;

/**
 * 数据库表名、MyBatis 审计字段、AI 安全防护、访问统计与全局异常处理常量枚举。
 */
public enum AiGuardConstant {

    /**
     * 防护拦截提示：调用凭证无效或过期。
     */
    ERROR_INVALID_TICKET("无效或已过期的调用凭证，请刷新页面重试"),

    /**
     * 防护拦截提示：AI 请求过于频繁。
     */
    ERROR_RATE_LIMITED("AI 解牌请求过于频繁，请稍后再试"),

    /**
     * 防护拦截提示：获取调用凭证过于频繁。
     */
    ERROR_TICKET_RATE_LIMITED("获取调用凭证过于频繁，请稍后再试"),

    /**
     * 防护提示：旧显式 AI 接口已被隐匿。
     */
    ERROR_ENDPOINT_NOT_FOUND("接口不存在"),

    /**
     * 全局异常兜底提示：参数不合法。
     */
    ERROR_BAD_REQUEST("请求参数不合法"),

    /**
     * 全局异常提示：请求体不可读或字段格式错。
     */
    ERROR_UNREADABLE_BODY("请求体格式错误或字段类型不合法"),

    /**
     * 全局异常提示：参数类型不匹配模板。
     */
    ERROR_PARAM_TYPE_MISMATCH("请求参数类型不合法：%s"),

    /**
     * 全局异常提示：缺失必填参数模板。
     */
    ERROR_MISSING_PARAM("缺少必填请求参数：%s"),

    /**
     * 全局异常兜底提示：状态异常请求失败。
     */
    ERROR_STATUS_FAILED("请求处理失败"),

    /**
     * 全局异常兜底提示：权限不足。
     */
    ERROR_ACCESS_DENIED("无权限执行该操作"),

    /**
     * 全局异常兜底提示：内部状态异常。
     */
    ERROR_INTERNAL_STATE("系统内部状态异常"),

    /**
     * 告警邮件标题：全局分钟调用达到阈值。
     */
    ALERT_TITLE_GLOBAL_FREQ("AI 解牌全局每分钟调用次数达到告警阈值"),

    /**
     * 告警邮件标题：高频刷量触发限流。
     */
    ALERT_TITLE_RATE_BLOCKED("AI 接口高频刷量触发限流拦截"),

    /**
     * 告警邮件标题：Token 消耗突增。
     */
    ALERT_TITLE_TOKEN_SPIKE("AI 模型 Token 消耗突增告警"),

    /**
     * 告警邮件主题前缀。
     */
    ALERT_MAIL_SUBJECT_PREFIX("【塔罗系统安全告警】"),

    /**
     * 告警详情 HTML 模板。
     */
    ALERT_MAIL_HTML_TEMPLATE("""
            <!DOCTYPE html>
            <html lang="zh-CN">
            <head>
              <meta charset="UTF-8" />
              <title>%s</title>
            </head>
            <body style="margin:0;padding:24px;background-color:#0f1226;font-family:'PingFang SC','Microsoft YaHei',Arial,sans-serif;color:#e6e8f5;">
              <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:580px;margin:0 auto;background-color:#191d3a;border:1px solid #6b2c3b;border-radius:14px;overflow:hidden;">
                <tr>
                  <td style="padding:22px 28px;background:linear-gradient(135deg,#3d1824,#21183b);border-bottom:1px solid #6b2c3b;">
                    <div style="font-size:11px;letter-spacing:2px;color:#f3a683;text-transform:uppercase;">ARCANA SECURITY GUARD · %s</div>
                    <h1 style="margin:8px 0 0;font-size:19px;color:#ffe6c7;font-weight:600;">%s</h1>
                  </td>
                </tr>
                <tr>
                  <td style="padding:24px 28px;">
                    <p style="margin:0 0 16px;font-size:13px;line-height:1.6;color:#cfd4ec;">
                      系统检测到 AI 解牌接口出现高频触发或突发大额 Token 消耗，请及时前往控制台核查访问日志与用户会话：
                    </p>
                    <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background-color:#11142c;border:1px solid #2b305c;border-radius:10px;">
                      %s
                    </table>
                    <p style="margin:18px 0 0;font-size:12px;color:#838ab3;">
                      触发时间：%s · 建议登录管理后台 /admin 查看「AI 防护与 Token 监控」并按需禁用异常账号。
                    </p>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """);

    /**
     * AI 防护配置属性前缀。
     */
    public static final String CONFIG_PREFIX_AI_GUARD = "tarot.ai-guard";

    /**
     * 数据库表名：用户表。
     */
    public static final String TABLE_USERS = "users";

    /**
     * 数据库表名：塔罗牌基础元数据表。
     */
    public static final String TABLE_TAROT_CARDS = "tarot_cards";

    /**
     * 数据库表名：塔罗牌阵定义表。
     */
    public static final String TABLE_TAROT_SPREADS = "tarot_spreads";

    /**
     * 数据库表名：塔罗牌位明细表。
     */
    public static final String TABLE_TAROT_SPREAD_POSITIONS = "tarot_spread_positions";

    /**
     * 数据库表名：塔罗占卜会话表。
     */
    public static final String TABLE_TAROT_SESSIONS = "tarot_sessions";

    /**
     * 数据库表名：会话抽牌明细表。
     */
    public static final String TABLE_TAROT_SESSION_CARDS = "tarot_session_cards";

    /**
     * 数据库表名：会话对话消息表。
     */
    public static final String TABLE_TAROT_SESSION_MESSAGES = "tarot_session_messages";

    /**
     * 数据库表名：网站访问审计日志表。
     */
    public static final String TABLE_SITE_ACCESS_LOGS = "site_access_logs";

    /**
     * 数据库表名：AI 调用与防护日志表。
     */
    public static final String TABLE_AI_USAGE_LOGS = "ai_usage_logs";

    /**
     * MyBatis 审计字段名：创建时间。
     */
    public static final String FIELD_CREATED_AT = "createdAt";

    /**
     * MyBatis 审计字段名：更新时间。
     */
    public static final String FIELD_UPDATED_AT = "updatedAt";

    /**
     * MyBatis 审计字段名：抽牌时间。
     */
    public static final String FIELD_DRAWN_AT = "drawnAt";

    /**
     * Redis 键前缀：一次性调用凭证。
     */
    public static final String REDIS_TICKET_PREFIX = "tarot:aiguard:ticket:";

    /**
     * Redis 键前缀：调用频次计数桶。
     */
    public static final String REDIS_RATE_PREFIX = "tarot:aiguard:rate:";

    /**
     * Redis 键前缀：Token 消耗累计桶。
     */
    public static final String REDIS_TOKEN_PREFIX = "tarot:aiguard:tokens:";

    /**
     * Redis 键前缀：告警邮件冷却标志。
     */
    public static final String REDIS_ALERT_COOL_PREFIX = "tarot:aiguard:alertcool:";

    /**
     * Redis 原子读取并删除 Lua 脚本（兼容 Redis 6.0+）。
     */
    public static final String GET_AND_DELETE_LUA =
            "local v = redis.call('GET', KEYS[1]); if v then redis.call('DEL', KEYS[1]); end; return v";

    /**
     * 告警类型：高频调用。
     */
    public static final String ALERT_TYPE_HIGH_FREQUENCY = "HIGH_FREQUENCY";

    /**
     * 告警类型：Token 消耗突增。
     */
    public static final String ALERT_TYPE_TOKEN_SPIKE = "TOKEN_SPIKE";

    /**
     * 展示名称常量：访客。
     */
    public static final String LABEL_VISITOR = "访客";

    /**
     * 展示名称常量：游客。
     */
    public static final String LABEL_GUEST_ZH = "游客";

    /**
     * 展示名称常量：自定义牌阵。
     */
    public static final String LABEL_CUSTOM_SPREAD = "自定义牌阵";

    /**
     * 统计编码常量：自定义牌阵。
     */
    public static final String CODE_CUSTOM_SPREAD = "custom";

    /**
     * 展示名称常量：未知牌阵。
     */
    public static final String LABEL_UNKNOWN_SPREAD = "未知牌阵";

    /**
     * 默认日志用户标识：guest。
     */
    public static final String USER_GUEST = "guest";

    /**
     * 默认日志用户标识：anonymous。
     */
    public static final String USER_ANONYMOUS = "anonymous";

    /**
     * 内部调用来源 IP 占位值。
     */
    public static final String SOURCE_INTERNAL = "internal";

    /**
     * 未知来源 IP 占位值。
     */
    public static final String UNKNOWN_VALUE = "unknown";

    /**
     * 日期时间格式化模式。
     */
    public static final String DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /**
     * 分钟时间桶格式化模式。
     */
    public static final String MIN_BUCKET_PATTERN = "yyyyMMddHHmm";

    /**
     * 小时时间桶格式化模式。
     */
    public static final String HOUR_BUCKET_PATTERN = "yyyyMMddHH";

    /**
     * 拦截原因：缺少一次性调用凭证。
     */
    public static final String BLOCK_MISSING_TICKET = "缺少一次性调用凭证 X-Oracle-Ticket";

    /**
     * 拦截原因：一次性调用凭证无效或重放。
     */
    public static final String BLOCK_INVALID_OR_REUSED_TICKET = "一次性调用凭证无效或已被重复使用";

    /**
     * 拦截原因模板：单用户每分钟超限。
     */
    public static final String BLOCK_USER_MIN_LIMIT = "单用户每分钟调用超限（%d/%d）";

    /**
     * 拦截原因模板：单用户每小时超限。
     */
    public static final String BLOCK_USER_HOUR_LIMIT = "单用户每小时调用超限（%d/%d）";

    /**
     * 拦截原因模板：全站每分钟超限。
     */
    public static final String BLOCK_GLOBAL_MIN_LIMIT = "全站每分钟调用超限（%d/%d）";

    /**
     * 告警原因：全局分钟调用突增。
     */
    public static final String ALERT_REASON_GLOBAL_MIN_SPIKE = "全局分钟调用突增";

    /**
     * 告警原因模板：单次调用 Token 异常。
     */
    public static final String ALERT_REASON_SINGLE_TOKENS = "单次调用 Token 消耗异常（%d tokens）";

    /**
     * 告警原因模板：10 分钟累计 Token 突增。
     */
    public static final String ALERT_REASON_10M_TOKENS = "10 分钟累计 Token 消耗突增（%d tokens）";

    /**
     * 告警原因模板：单日累计 Token 达上限。
     */
    public static final String ALERT_REASON_DAILY_TOKENS = "单日累计 Token 消耗达到上限（%d tokens）";

    /**
     * 告警详情键：触发原因。
     */
    public static final String DETAIL_REASON = "触发原因";

    /**
     * 告警详情键：触发用户。
     */
    public static final String DETAIL_USER = "触发用户";

    /**
     * 告警详情键：来源 IP。
     */
    public static final String DETAIL_IP = "来源 IP";

    /**
     * 告警详情键：目标接口。
     */
    public static final String DETAIL_ENDPOINT = "目标接口";

    /**
     * 告警详情值：未登录访客。
     */
    public static final String DETAIL_GUEST_USER = "未登录访客";

    /**
     * 告警详情键：当前分钟全局调用数。
     */
    public static final String DETAIL_GLOBAL_MIN_CALLS = "当前分钟全局调用数";

    /**
     * 告警详情键：当前用户分钟调用数。
     */
    public static final String DETAIL_USER_MIN_CALLS = "当前用户分钟调用数";

    /**
     * 告警详情键：当前用户小时调用数。
     */
    public static final String DETAIL_USER_HOUR_CALLS = "当前用户小时调用数";

    /**
     * 告警详情键：单日累计 Token。
     */
    public static final String DETAIL_DAILY_TOKENS = "单日累计 Token";

    /**
     * 告警详情键：本次请求 Token。
     */
    public static final String DETAIL_CALL_TOKENS = "本次请求 Token";

    /**
     * 告警详情键：10 分钟累计 Token。
     */
    public static final String DETAIL_10M_TOKENS = "10 分钟累计 Token";

    /**
     * 告警详情键：当日累计 Token。
     */
    public static final String DETAIL_TODAY_TOKENS = "当日累计 Token";

    /**
     * 告警详情值模板：单次请求 Token 明细。
     */
    public static final String DETAIL_CALL_TOKENS_FORMAT = "%d (输入 %d / 输出 %d)";

    /**
     * Redis 键前缀：一次性凭证签发频控计数桶。
     */
    public static final String REDIS_TICKET_RATE_PREFIX = "tarot:aiguard:trate:";

    private final String value;

    /**
     * 构造 AI 防护与通用常量枚举项。
     *
     * @param value 常量文本值
     */
    AiGuardConstant(String value) {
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
