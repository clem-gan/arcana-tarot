package com.gyp.tarot.enums;

import java.util.Set;

/**
 * 认证、授权、Redis 键值前缀、邮件验证模板与管理员操作提示常量枚举。
 */
public enum AuthConstant {

    /**
     * 安全提示：未登录或令牌过期。
     */
    ERROR_UNAUTHORIZED("未登录或登录已过期，请重新登录"),

    /**
     * 安全提示：无管理员权限。
     */
    ERROR_ADMIN_REQUIRED("无权限访问该资源，需要管理员权限"),

    /**
     * 校验提示：邮箱格式无效。
     */
    ERROR_INVALID_EMAIL("请输入有效的邮箱地址"),

    /**
     * 校验提示：邮箱已被注册模板。
     */
    ERROR_EMAIL_REGISTERED("该邮箱已被注册：%s"),

    /**
     * 校验提示：邮箱尚未注册模板。
     */
    ERROR_EMAIL_NOT_REGISTERED("该邮箱尚未注册：%s"),

    /**
     * 状态提示：账号已被禁用。
     */
    ERROR_ACCOUNT_DISABLED("当前账号已被禁用，请联系管理员"),

    /**
     * 频控提示：验证码发送冷却中。
     */
    ERROR_CODE_COOLDOWN("验证码发送过于频繁，请稍后再试"),

    /**
     * 校验提示：注册码目标为空。
     */
    ERROR_CODE_TARGET_BLANK("目标账号或邮箱不能为空"),

    /**
     * 校验提示：注册请求体为空。
     */
    ERROR_REGISTER_BODY_NULL("注册参数不能为空"),

    /**
     * 校验提示：用户名格式不合法。
     */
    ERROR_USERNAME_INVALID("用户名必须为 3-32 位字母、数字、下划线或短横线"),

    /**
     * 校验提示：密码长度不合法。
     */
    ERROR_PASSWORD_LENGTH("密码长度必须在 6 到 64 位之间"),

    /**
     * 校验提示：邮箱超长。
     */
    ERROR_EMAIL_TOO_LONG("邮箱长度不能超过 128 位"),

    /**
     * 校验提示：邮箱格式不正确。
     */
    ERROR_EMAIL_MALFORMED("邮箱格式不正确"),

    /**
     * 校验提示：昵称超长。
     */
    ERROR_NICKNAME_TOO_LONG("昵称长度不能超过 64 位"),

    /**
     * 校验提示：缺少注册验证码。
     */
    ERROR_VERIFY_CODE_REQUIRED("请先获取并填写注册验证码"),

    /**
     * 校验提示：绑定邮箱注册时必须填写验证码。
     */
    ERROR_EMAIL_VERIFY_CODE_REQUIRED("绑定邮箱注册时必须填写邮箱验证码"),

    /**
     * 限流提示：认证/发码请求过于频繁。
     */
    ERROR_TOO_MANY_AUTH_REQUESTS("操作过于频繁，请稍后再试"),

    /**
     * 校验提示：注册验证码无效或过期。
     */
    ERROR_REGISTER_CODE_INVALID("注册验证码无效或已过期"),

    /**
     * 并发锁提示：重复提交注册。
     */
    ERROR_REGISTER_IN_PROGRESS("注册请求处理中，请勿重复提交"),

    /**
     * 校验提示：用户名已存在模板。
     */
    ERROR_USERNAME_EXISTS("用户名已存在：%s"),

    /**
     * 校验提示：用户名或昵称命中保留词或管理员标识。
     */
    ERROR_NAME_UNAVAILABLE("昵称不可用"),

    /**
     * 校验提示：登录请求参数为空。
     */
    ERROR_LOGIN_PARAMS_BLANK("用户名和密码不能为空"),

    /**
     * 防爆破提示：账号临时锁定剩余秒数模板。
     */
    ERROR_LOGIN_LOCKED_REMAIN("登录失败次数过多，账号已临时锁定，请 %d 秒后再试"),

    /**
     * 防爆破提示：连续失败达到上限锁定分钟数模板。
     */
    ERROR_LOGIN_LOCKED_LIMIT("连续登录失败达到上限，账号已锁定 %d 分钟"),

    /**
     * 登录提示：用户名或密码错误剩余次数模板。
     */
    ERROR_BAD_CREDENTIALS("用户名或密码错误（剩余尝试次数：%d）"),

    /**
     * 校验提示：邮箱登录验证码为空。
     */
    ERROR_LOGIN_EMAIL_CODE_BLANK("邮箱验证码不能为空"),

    /**
     * 校验提示：邮箱验证码无效或过期。
     */
    ERROR_EMAIL_CODE_INVALID("邮箱验证码无效或已过期"),

    /**
     * 校验提示：用户不存在。
     */
    ERROR_USER_NOT_FOUND("用户不存在"),

    /**
     * 管理提示：目标状态为空。
     */
    ERROR_TARGET_STATUS_NULL("目标状态不能为空"),

    /**
     * 管理提示：禁止禁用自己。
     */
    ERROR_CANNOT_DISABLE_SELF("管理员不能禁用自己的账号"),

    /**
     * 管理提示：目标用户不存在模板。
     */
    ERROR_TARGET_USER_NOT_FOUND("目标用户不存在：%s"),

    /**
     * 管理提示：目标角色为空。
     */
    ERROR_TARGET_ROLE_NULL("目标角色不能为空"),

    /**
     * 管理提示：禁止取消自己管理员权限。
     */
    ERROR_CANNOT_DEMOTE_SELF("管理员不能取消自己的管理员权限"),

    /**
     * 会话校验提示：无权访问他人占卜会话。
     */
    ERROR_FORBIDDEN_SESSION("无权访问他人的占卜会话"),

    /**
     * 邮件服务错误：邮件发送器未初始化。
     */
    ERROR_MAIL_NOT_INITIALIZED("邮件服务未初始化，请检查 SMTP 配置"),

    /**
     * 邮件服务错误：发件人地址未配置。
     */
    ERROR_MAIL_FROM_BLANK("发件人邮箱地址未配置（tarot.mail.from）"),

    /**
     * 邮件服务错误：邮件投递失败。
     */
    ERROR_MAIL_SEND_FAILED("邮件发送失败，请稍后重试"),

    /**
     * 邮件标题前缀模板。
     */
    MAIL_VERIFY_SUBJECT_FORMAT("【塔罗占卜】%s验证码"),

    /**
     * 登录验证码邮件标题。
     */
    MAIL_TITLE_LOGIN("邮箱登录验证码"),

    /**
     * 注册验证码邮件标题。
     */
    MAIL_TITLE_REGISTER("注册账号验证码"),

    /**
     * 登录验证码邮件引导语。
     */
    MAIL_DESC_LOGIN("你正在使用邮箱验证码登录塔罗占卜系统，请输入以下验证码完成身份验证："),

    /**
     * 注册验证码邮件引导语。
     */
    MAIL_DESC_REGISTER("感谢注册塔罗占卜系统，请输入以下验证码完成账号注册验证："),

    /**
     * HTML 验证码邮件模板。
     */
    MAIL_VERIFY_HTML_TEMPLATE("""
            <!DOCTYPE html>
            <html lang="zh-CN">
            <head>
              <meta charset="UTF-8" />
              <title>%s</title>
            </head>
            <body style="margin:0;padding:24px;background-color:#0f1226;font-family:'PingFang SC','Microsoft YaHei',Arial,sans-serif;color:#e6e8f5;">
              <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:520px;margin:0 auto;background-color:#191d3a;border:1px solid #353b6e;border-radius:14px;overflow:hidden;">
                <tr>
                  <td style="padding:24px 28px;background:linear-gradient(135deg,#252250,#1a1f44);border-bottom:1px solid #353b6e;text-align:center;">
                    <div style="font-size:12px;letter-spacing:3px;color:#d9b86c;text-transform:uppercase;">ARCANA SANCTUARY</div>
                    <h1 style="margin:8px 0 0;font-size:20px;color:#f5e6c4;font-weight:600;">塔罗占卜系统 · %s</h1>
                  </td>
                </tr>
                <tr>
                  <td style="padding:28px;">
                    <p style="margin:0 0 18px;font-size:14px;line-height:1.7;color:#cfd4ec;">%s</p>
                    <div style="margin:20px 0;padding:18px 16px;background-color:#11142c;border:1px dashed #d9b86c;border-radius:10px;text-align:center;">
                      <span style="font-size:32px;font-weight:700;letter-spacing:8px;color:#f7d58b;">%s</span>
                    </div>
                    <p style="margin:0 0 10px;font-size:13px;color:#b8bfe0;">该验证码在 <strong style="color:#f5e6c4;">%d 分钟</strong> 内有效，仅限本人单次使用。</p>
                    <p style="margin:0;font-size:12px;color:#838ab3;">如非本人操作，请忽略本邮件，切勿将验证码泄露给他人。</p>
                  </td>
                </tr>
                <tr>
                  <td style="padding:14px 28px;background-color:#141731;border-top:1px solid #2b305c;text-align:center;font-size:11px;color:#7279a3;">
                    此邮件由系统自动发送，请勿直接回复
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """);

    /**
     * 认证配置属性前缀。
     */
    public static final String CONFIG_PREFIX_AUTH = "tarot.auth";

    /**
     * 邮件配置属性前缀。
     */
    public static final String CONFIG_PREFIX_MAIL = "tarot.mail";

    /**
     * 认证存储后端开关配置键。
     */
    public static final String PROP_AUTH_STORE_TYPE = "tarot.auth.store-type";

    /**
     * Redis 认证存储类型标识。
     */
    public static final String STORE_TYPE_REDIS = "redis";

    /**
     * 内存认证存储类型标识。
     */
    public static final String STORE_TYPE_MEMORY = "memory";

    /**
     * Bearer 令牌类型值。
     */
    public static final String TOKEN_TYPE_BEARER = "Bearer";

    /**
     * Spring Security 角色授权前缀。
     */
    public static final String ROLE_PREFIX = "ROLE_";

    /**
     * 方法级管理员鉴权表达式。
     */
    public static final String PREAUTH_HAS_ROLE_ADMIN = "hasRole('ADMIN')";

    /**
     * 用户名校验正则。
     */
    public static final String USERNAME_PATTERN = "^[a-zA-Z0-9_-]{3,32}$";

    /**
     * 邮箱校验正则。
     */
    public static final String EMAIL_PATTERN = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    /**
     * 6 位验证码格式化模板。
     */
    public static final String SIX_DIGIT_FORMAT = "%06d";

    /**
     * 密码最小长度。
     */
    public static final int PASSWORD_MIN_LEN = 6;

    /**
     * 密码最大长度。
     */
    public static final int PASSWORD_MAX_LEN = 64;

    /**
     * 邮箱最大长度。
     */
    public static final int EMAIL_MAX_LEN = 128;

    /**
     * 昵称最大长度。
     */
    public static final int NICKNAME_MAX_LEN = 64;

    /**
     * 注册分布式锁持有秒数。
     */
    public static final long REGISTER_LOCK_SECONDS = 10L;

    /**
     * Redis 键前缀：登录令牌。
     */
    public static final String REDIS_TOKEN_PREFIX = "tarot:auth:token:";

    /**
     * Redis 键前缀：用户活跃令牌集合。
     */
    public static final String REDIS_USER_TOKENS_PREFIX = "tarot:auth:user_tokens:";

    /**
     * Redis 键前缀：注册并发锁。
     */
    public static final String REDIS_REG_LOCK_PREFIX = "tarot:auth:reg:lock:";

    /**
     * Redis 键前缀：分用途邮箱验证码。
     */
    public static final String REDIS_EMAIL_CODE_PREFIX = "tarot:auth:email:code:";

    /**
     * Redis 键前缀：分用途发送冷却。
     */
    public static final String REDIS_EMAIL_COOLDOWN_PREFIX = "tarot:auth:email:cooldown:";

    /**
     * Redis 键前缀：登录失败计数。
     */
    public static final String REDIS_LOGIN_FAIL_PREFIX = "tarot:auth:login:fail:";

    /**
     * Redis 键前缀：登录锁定标志。
     */
    public static final String REDIS_LOGIN_LOCK_PREFIX = "tarot:auth:login:lock:";

    /**
     * Redis 键：用户令牌载荷分隔符。
     */
    public static final String PAYLOAD_DELIM = "|";

    /**
     * Redis 令牌载荷解析正则分隔符。
     */
    public static final String PAYLOAD_SPLIT_REGEX = "\\|";

    /**
     * 占位标识值："1"。
     */
    public static final String FLAG_ONE = "1";

    /**
     * 安全错误响应 JSON 模板。
     */
    public static final String JSON_ERROR_FORMAT = "{\"error\":\"%s\"}";

    /**
     * SQL 单条限制后缀。
     */
    public static final String SQL_LIMIT_1 = "LIMIT 1";

    /**
     * 默认发件人显示名。
     */
    public static final String DEFAULT_MAIL_FROM_NAME = "塔罗占卜系统";

    /**
     * Redis 键前缀：认证/发码接口频控计数。
     */
    public static final String REDIS_RATE_PREFIX = "tarot:auth:rate:";

    /**
     * 账号安全锁定标准前缀（基于用户主键 ID）。
     */
    public static final String LOCK_USER_ID_PREFIX = "uid:";

    /**
     * Redis 原子校验并消费验证码 Lua 脚本。
     */
    public static final String VERIFY_AND_CONSUME_CODE_LUA =
            "local v = redis.call('GET', KEYS[1]); if v and v == ARGV[1] then redis.call('DEL', KEYS[1]); return 1; end; return 0;";

    /**
     * Redis 原子校验锁归属并释放分布式锁 Lua 脚本。
     */
    public static final String RELEASE_LOCK_LUA =
            "if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]); end; return 0;";

    /**
     * 内存模式缓存容器触发过期清理的容量阈值。
     */
    public static final int IN_MEMORY_CLEANUP_THRESHOLD = 256;

    /**
     * 注册用户名及昵称禁止包含的保留关键词集合（标准化去分隔符与转小写后按子串匹配）。
     */
    public static final Set<String> RESERVED_NAME_KEYWORDS = Set.of(
            "admin",
            "administrator",
            "superadmin",
            "sysadmin",
            "moderator",
            "webmaster",
            "official",
            "管理员",
            "超管",
            "超级管理员",
            "官方",
            "客服",
            "站长",
            "系统管理员",
            "系统通知",
            "运维",
            "版主"
    );

    /**
     * 注册用户名及昵称禁止精确占用的系统保留词集合（含去除尾部数字后精确匹配）。
     */
    public static final Set<String> RESERVED_EXACT_NAMES = Set.of(
            "root",
            "system",
            "sys",
            "staff",
            "support",
            "owner",
            "guest",
            "anonymous",
            "null",
            "undefined",
            "系统",
            "游客",
            "匿名"
    );

    private final String value;

    /**
     * 构造认证常量枚举项。
     *
     * @param value 常量文本值
     */
    AuthConstant(String value) {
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
