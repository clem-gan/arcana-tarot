package com.gyp.tarot.enums;

/**
 * REST 接口路径、静态页面路由、HTTP 请求头、分页边界与通用 JSON 字段名集中常量枚举。
 */
public enum ApiPathConstant {

    /**
     * 运行时路径及响应提示枚举占位。
     */
    DEFAULT("api");

    /**
     * 健康检查接口路径。
     */
    public static final String API_HEALTH = "/api/health";

    /**
     * Spring Boot 默认错误转发路径。
     */
    public static final String ERROR_PATH = "/error";

    /**
     * 认证模块基础路径。
     */
    public static final String API_AUTH_BASE = "/api/auth";

    /**
     * 发送邮件验证码相对路径。
     */
    public static final String AUTH_EMAIL_CODE = "/email/code";

    /**
     * 发送注册验证码相对路径。
     */
    public static final String AUTH_REGISTER_CODE = "/register/code";

    /**
     * 注册新用户相对路径。
     */
    public static final String AUTH_REGISTER = "/register";

    /**
     * 账号密码登录相对路径。
     */
    public static final String AUTH_LOGIN = "/login";

    /**
     * 邮箱验证码登录相对路径。
     */
    public static final String AUTH_LOGIN_EMAIL = "/login/email";

    /**
     * 注销登录相对路径。
     */
    public static final String AUTH_LOGOUT = "/logout";

    /**
     * 当前用户信息查询相对路径。
     */
    public static final String AUTH_ME = "/me";

    /**
     * 认证公开接口全路径：发送邮箱验证码。
     */
    public static final String FULL_AUTH_EMAIL_CODE = API_AUTH_BASE + AUTH_EMAIL_CODE;

    /**
     * 认证公开接口全路径：发送注册验证码。
     */
    public static final String FULL_AUTH_REGISTER_CODE = API_AUTH_BASE + AUTH_REGISTER_CODE;

    /**
     * 认证公开接口全路径：注册。
     */
    public static final String FULL_AUTH_REGISTER = API_AUTH_BASE + AUTH_REGISTER;

    /**
     * 认证公开接口全路径：密码登录。
     */
    public static final String FULL_AUTH_LOGIN = API_AUTH_BASE + AUTH_LOGIN;

    /**
     * 认证公开接口全路径：邮箱验证码登录。
     */
    public static final String FULL_AUTH_LOGIN_EMAIL = API_AUTH_BASE + AUTH_LOGIN_EMAIL;

    /**
     * 认证受保护接口全路径：当前用户信息。
     */
    public static final String FULL_AUTH_ME = API_AUTH_BASE + AUTH_ME;

    /**
     * 认证受保护接口全路径：注销登录。
     */
    public static final String FULL_AUTH_LOGOUT = API_AUTH_BASE + AUTH_LOGOUT;

    /**
     * 塔罗核心业务基础路径。
     */
    public static final String API_TAROT_BASE = "/api/tarot";

    /**
     * 抽牌接口相对路径。
     */
    public static final String TAROT_DRAW = "/draw";

    /**
     * 每日单牌今日状态查询相对路径。
     */
    public static final String TAROT_DRAW_DAILY = "/draw/daily";

    /**
     * 牌库查询接口相对路径。
     */
    public static final String TAROT_CARDS = "/cards";

    /**
     * 牌阵列表接口相对路径。
     */
    public static final String TAROT_SPREADS = "/spreads";

    /**
     * 按编码查询牌阵接口相对路径。
     */
    public static final String TAROT_SPREAD_BY_CODE = "/spreads/{code}";

    /**
     * 单牌知识文档查询相对路径。
     */
    public static final String TAROT_KNOWLEDGE_CARD = "/knowledge/cards/{code}";

    /**
     * 按文档键查询知识文档相对路径（支持含斜杠的 {@code rag_doc_key}）。
     */
    public static final String TAROT_KNOWLEDGE_DOC = "/knowledge/doc";

    /**
     * RAG 语义检索相对路径。
     */
    public static final String TAROT_KNOWLEDGE_SEARCH = "/knowledge/search";

    /**
     * 旧显式 AI 占卜接口相对路径。
     */
    public static final String TAROT_READING = "/reading";

    /**
     * 旧显式 AI 追问接口相对路径。
     */
    public static final String TAROT_CHAT = "/chat";

    /**
     * 个人会话分页查询相对路径。
     */
    public static final String TAROT_SESSIONS = "/sessions";

    /**
     * 单个会话查询/清理相对路径。
     */
    public static final String TAROT_SESSION_BY_ID = "/sessions/{sessionId}";

    /**
     * 公开接口全路径：塔罗牌库。
     */
    public static final String FULL_TAROT_CARDS = API_TAROT_BASE + TAROT_CARDS;

    /**
     * 公开接口全路径：牌阵列表。
     */
    public static final String FULL_TAROT_SPREADS = API_TAROT_BASE + TAROT_SPREADS;

    /**
     * 公开接口全路径通配：牌阵详情。
     */
    public static final String FULL_TAROT_SPREADS_WILDCARD = API_TAROT_BASE + TAROT_SPREADS + "/**";

    /**
     * 公开接口全路径：抽牌。
     */
    public static final String FULL_TAROT_DRAW = API_TAROT_BASE + TAROT_DRAW;

    /**
     * 公开接口全路径：每日单牌今日状态。
     */
    public static final String FULL_TAROT_DRAW_DAILY = API_TAROT_BASE + TAROT_DRAW_DAILY;

    /**
     * 公开接口全路径通配：知识库检索。
     */
    public static final String FULL_TAROT_KNOWLEDGE_WILDCARD = API_TAROT_BASE + "/knowledge/**";

    /**
     * 旧显式 AI 占卜全路径。
     */
    public static final String FULL_TAROT_READING = API_TAROT_BASE + TAROT_READING;

    /**
     * 旧显式 AI 追问全路径。
     */
    public static final String FULL_TAROT_CHAT = API_TAROT_BASE + TAROT_CHAT;

    /**
     * 个人历史会话列表全路径。
     */
    public static final String FULL_TAROT_SESSIONS = API_TAROT_BASE + TAROT_SESSIONS;

    /**
     * 个人历史会话详情全路径通配。
     */
    public static final String FULL_TAROT_SESSIONS_WILDCARD = FULL_TAROT_SESSIONS + "/**";

    /**
     * 隐匿化 AI 网关控制器基础路径。
     */
    public static final String API_ORACLE_BASE = "/api/v1/arcana/oracle";

    /**
     * 隐匿 AI 网关全路径通配。
     */
    public static final String API_ORACLE_WILDCARD = API_ORACLE_BASE + "/**";

    /**
     * 签发一次性调用凭证相对路径。
     */
    public static final String ORACLE_TICKET = "/ticket";

    /**
     * 隐匿 AI 占卜解牌相对路径。
     */
    public static final String ORACLE_INVOKE = "/invoke";

    /**
     * 隐匿 AI 流式占卜解牌相对路径（SSE）。
     */
    public static final String ORACLE_INVOKE_STREAM = "/invoke/stream";

    /**
     * 隐匿 AI 多轮追问相对路径。
     */
    public static final String ORACLE_CONTINUE = "/continue";

    /**
     * 隐匿 AI 流式多轮追问相对路径（SSE）。
     */
    public static final String ORACLE_CONTINUE_STREAM = "/continue/stream";

    /**
     * 隐匿 AI 占卜全路径。
     */
    public static final String FULL_ORACLE_INVOKE = API_ORACLE_BASE + ORACLE_INVOKE;

    /**
     * 隐匿 AI 流式占卜全路径。
     */
    public static final String FULL_ORACLE_INVOKE_STREAM = API_ORACLE_BASE + ORACLE_INVOKE_STREAM;

    /**
     * 隐匿 AI 追问全路径。
     */
    public static final String FULL_ORACLE_CONTINUE = API_ORACLE_BASE + ORACLE_CONTINUE;

    /**
     * 隐匿 AI 流式追问全路径。
     */
    public static final String FULL_ORACLE_CONTINUE_STREAM = API_ORACLE_BASE + ORACLE_CONTINUE_STREAM;

    /**
     * 管理员后台接口基础路径。
     */
    public static final String API_ADMIN_BASE = "/api/admin";

    /**
     * 管理员后台全路径通配。
     */
    public static final String API_ADMIN_WILDCARD = API_ADMIN_BASE + "/**";

    /**
     * 管理员用户列表相对路径。
     */
    public static final String ADMIN_USERS = "/users";

    /**
     * 管理员修改用户状态相对路径。
     */
    public static final String ADMIN_USER_STATUS = "/users/{userId}/status";

    /**
     * 管理员修改用户角色相对路径。
     */
    public static final String ADMIN_USER_ROLE = "/users/{userId}/role";

    /**
     * 管理员全站会话列表相对路径。
     */
    public static final String ADMIN_SESSIONS = "/sessions";

    /**
     * 管理员会话详情/删除相对路径。
     */
    public static final String ADMIN_SESSION_BY_ID = "/sessions/{sessionId}";

    /**
     * 管理员知识库统计相对路径。
     */
    public static final String ADMIN_KNOWLEDGE_STATS = "/knowledge/stats";

    /**
     * 管理员知识库重建索引相对路径。
     */
    public static final String ADMIN_KNOWLEDGE_REINDEX = "/knowledge/reindex";

    /**
     * 管理员访问统计总览相对路径。
     */
    public static final String ADMIN_ANALYTICS_OVERVIEW = "/analytics/overview";

    /**
     * 管理员访问日志分页查询相对路径。
     */
    public static final String ADMIN_ANALYTICS_LOGS = "/analytics/logs";

    /**
     * 管理员 AI 调用与防护日志查询相对路径。
     */
    public static final String ADMIN_ANALYTICS_AI_USAGE = "/analytics/ai-usage";

    /**
     * 管理员反爬虫与黑名单概览相对路径。
     */
    public static final String ADMIN_SECURITY_SUMMARY = "/security/summary";

    /**
     * 管理员黑名单列表/新增相对路径。
     */
    public static final String ADMIN_SECURITY_BLACKLIST = "/security/blacklist";

    /**
     * 管理员解除黑名单相对路径。
     */
    public static final String ADMIN_SECURITY_BLACKLIST_BY_ID = "/security/blacklist/{id}";

    /**
     * 管理员爬虫拦截日志相对路径。
     */
    public static final String ADMIN_SECURITY_CRAWLERS = "/security/crawlers";

    /**
     * 前台首页路由。
     */
    public static final String PAGE_ROOT = "/";

    /**
     * 前台静态入口页面。
     */
    public static final String PAGE_INDEX = "/index.html";

    /**
     * 后台控制台路由。
     */
    public static final String PAGE_ADMIN = "/admin";

    /**
     * 后台控制台静态页面。
     */
    public static final String PAGE_ADMIN_HTML = "/admin.html";

    /**
     * 后台路由转发视图名。
     */
    public static final String FORWARD_ADMIN_HTML = "forward:/admin.html";

    /**
     * CSS 静态资源通配路径。
     */
    public static final String STATIC_CSS_WILDCARD = "/css/**";

    /**
     * JS 静态资源通配路径。
     */
    public static final String STATIC_JS_WILDCARD = "/js/**";

    /**
     * 静态 CSS 路径前缀。
     */
    public static final String PREFIX_CSS = "/css/";

    /**
     * 静态 JS 路径前缀。
     */
    public static final String PREFIX_JS = "/js/";

    /**
     * 站点图标路径。
     */
    public static final String STATIC_FAVICON = "/favicon.svg";

    /**
     * 一次性 AI 调用凭证请求头名称。
     */
    public static final String HEADER_ORACLE_TICKET = "X-Oracle-Ticket";

    /**
     * 匿名访客标识请求头名称。
     */
    public static final String HEADER_VISITOR_ID = "X-Visitor-Id";

    /**
     * 客户端设备唯一标识请求头名称。
     */
    public static final String HEADER_DEVICE_ID = "X-Device-Id";

    /**
     * 代理真实 IP 请求头名称：X-Forwarded-For。
     */
    public static final String HEADER_X_FORWARDED_FOR = "X-Forwarded-For";

    /**
     * 代理真实 IP 请求头名称：X-Real-IP。
     */
    public static final String HEADER_X_REAL_IP = "X-Real-IP";

    /**
     * 浏览器客户端标识请求头名称。
     */
    public static final String HEADER_USER_AGENT = "User-Agent";

    /**
     * 请求来源页请求头名称。
     */
    public static final String HEADER_REFERER = "Referer";

    /**
     * 禁用反向代理缓冲的响应头名称。
     */
    public static final String HEADER_ACCEL_BUFFERING = "X-Accel-Buffering";

    /**
     * 响应头开关值：关闭。
     */
    public static final String VALUE_NO = "no";

    /**
     * SSE 响应防缓存头值。
     */
    public static final String VALUE_NO_CACHE = "no-cache, no-transform";

    /**
     * SSE 事件类型：抽牌与会话元数据。
     */
    public static final String SSE_EVENT_META = "meta";

    /**
     * SSE 事件类型：大模型增量文本块。
     */
    public static final String SSE_EVENT_DELTA = "delta";

    /**
     * SSE 事件类型：流式生成完成与用量汇总。
     */
    public static final String SSE_EVENT_DONE = "done";

    /**
     * SSE 事件类型：流式异常通知。
     */
    public static final String SSE_EVENT_ERROR = "error";

    /**
     * Bearer 令牌认证头前缀。
     */
    public static final String BEARER_PREFIX = "Bearer ";

    /**
     * 默认分页页码字符串。
     */
    public static final String DEFAULT_PAGE_PARAM = "1";

    /**
     * 默认分页大小字符串。
     */
    public static final String DEFAULT_PAGE_SIZE_PARAM = "20";

    /**
     * 默认知识库检索返回条数字符串。
     */
    public static final String DEFAULT_KNOWLEDGE_LIMIT_PARAM = "5";

    /**
     * 默认统计趋势天数字符串。
     */
    public static final String DEFAULT_ANALYTICS_DAYS_PARAM = "7";

    /**
     * 默认抽牌范围参数字符串。
     */
    public static final String DEFAULT_DECK_SCOPE_PARAM = "FULL_78";

    /**
     * 最小分页页码。
     */
    public static final long MIN_PAGE = 1L;

    /**
     * 最小分页条数。
     */
    public static final long MIN_PAGE_SIZE = 1L;

    /**
     * 最大分页条数。
     */
    public static final long MAX_PAGE_SIZE = 100L;

    /**
     * 最小趋势统计天数。
     */
    public static final int MIN_ANALYTICS_DAYS = 1;

    /**
     * 最大趋势统计天数。
     */
    public static final int MAX_ANALYTICS_DAYS = 30;

    /**
     * 知识库检索单次最大返回条数。
     */
    public static final int MAX_KNOWLEDGE_SEARCH_LIMIT = 20;

    /**
     * 热门访问路径排行显示条数上限。
     */
    public static final int TOP_PATHS_LIMIT = 10;

    /**
     * JSON 响应键：注销状态。
     */
    public static final String KEY_LOGGED_OUT = "loggedOut";

    /**
     * JSON 响应键：删除状态。
     */
    public static final String KEY_DELETED = "deleted";

    /**
     * JSON 响应键：移除状态。
     */
    public static final String KEY_REMOVED = "removed";

    /**
     * JSON 响应键：主键 ID。
     */
    public static final String KEY_ID = "id";

    /**
     * JSON 响应键：会话 ID。
     */
    public static final String KEY_SESSION_ID = "sessionId";

    /**
     * JSON 响应键：一次性调用凭证。
     */
    public static final String KEY_TICKET = "ticket";

    /**
     * JSON 响应键：凭证过期秒数。
     */
    public static final String KEY_EXPIRES_IN_SECONDS = "expiresInSeconds";

    /**
     * 匿名访客标识 {@code X-Visitor-Id} 合法格式正则。
     */
    public static final String VISITOR_ID_PATTERN = "^[a-zA-Z0-9_-]{8,64}$";

    /**
     * 客户端设备标识 {@code X-Device-Id} 合法格式正则。
     */
    public static final String DEVICE_ID_PATTERN = "^[a-zA-Z0-9_-]{6,64}$";

    private final String value;

    /**
     * 构造路径常量枚举项。
     *
     * @param value 常量文本值
     */
    ApiPathConstant(String value) {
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
