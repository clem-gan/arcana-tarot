package com.gyp.tarot.security;

import com.gyp.tarot.config.TarotAiGuardProperties;
import com.gyp.tarot.controller.OracleController;
import com.gyp.tarot.entity.SiteAccessLogEntity;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.mapper.SiteAccessLogMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/**
 * 网站访问信息采集过滤器，记录前台页面与核心业务接口的 PV/UV、耗时及来源信息。
 */
@Component
public class SiteAccessTrackingFilter extends OncePerRequestFilter {

    /**
     * 日志记录器。
     */
    private static final Logger log = LoggerFactory.getLogger(SiteAccessTrackingFilter.class);

    /**
     * 匿名访客标识前部前缀。
     */
    private static final String ANON_PREFIX = "anon_";

    /**
     * 哈希计算异常时的降级访客标识。
     */
    private static final String ANON_UNKNOWN = "anon_unknown";

    /**
     * 合法访客请求头正则匹配器。
     */
    private static final Pattern VISITOR_ID_REGEX = Pattern.compile(ApiPathConstant.VISITOR_ID_PATTERN);

    /**
     * 网站访问日志持久化 Mapper。
     */
    private final SiteAccessLogMapper siteAccessLogMapper;

    /**
     * AI 防护与代理配置属性。
     */
    private final TarotAiGuardProperties aiGuardProperties;

    /**
     * 构造网站访问统计过滤器。
     *
     * @param siteAccessLogMapper 访问日志 Mapper
     * @param aiGuardProperties   AI 防护与代理配置属性
     */
    public SiteAccessTrackingFilter(
            SiteAccessLogMapper siteAccessLogMapper,
            TarotAiGuardProperties aiGuardProperties
    ) {
        this.siteAccessLogMapper = siteAccessLogMapper;
        this.aiGuardProperties = aiGuardProperties;
    }

    /**
     * 统计合法前台及业务接口请求耗时并在请求结束后异步/容错落库访问日志。
     *
     * @param request     HTTP 请求对象
     * @param response    HTTP 响应对象
     * @param filterChain Servlet 过滤链
     * @throws ServletException Servlet 处理异常
     * @throws IOException      IO 异常
     */
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!shouldTrack(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        long startNs = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = Math.max((System.nanoTime() - startNs) / 1_000_000L, 0L);
            persistLogSafely(request, response, path, durationMs);
        }
    }

    /**
     * 判断当前请求路径是否纳入网站访问流量统计（排除后台自访与静态资源）。
     *
     * @param path 请求 URI 路径
     * @return {@code true} 表示需要采集日志
     */
    private boolean shouldTrack(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        if (path.startsWith(ApiPathConstant.API_ADMIN_BASE)
                || path.equals(ApiPathConstant.PAGE_ADMIN)
                || path.equals(ApiPathConstant.PAGE_ADMIN_HTML)
                || path.startsWith(ApiPathConstant.PREFIX_CSS)
                || path.startsWith(ApiPathConstant.PREFIX_JS)
                || path.equals(ApiPathConstant.STATIC_FAVICON)
                || path.equals(ApiPathConstant.API_HEALTH)
                || path.equals(ApiPathConstant.ERROR_PATH)) {
            return false;
        }
        return path.equals(ApiPathConstant.PAGE_ROOT)
                || path.equals(ApiPathConstant.PAGE_INDEX)
                || path.startsWith(ApiPathConstant.API_TAROT_BASE)
                || path.startsWith(ApiPathConstant.API_ORACLE_BASE)
                || path.startsWith(ApiPathConstant.API_AUTH_BASE);
    }

    /**
     * 安全写入单条访问审计日志，异常仅记录调试日志而不影响主业务返回。
     *
     * @param request    HTTP 请求对象
     * @param response   HTTP 响应对象
     * @param path       请求路径
     * @param durationMs 请求执行耗时（毫秒）
     */
    private void persistLogSafely(
            HttpServletRequest request,
            HttpServletResponse response,
            String path,
            long durationMs
    ) {
        try {
            String ip = OracleController.extractClientIp(request, aiGuardProperties.isTrustProxyHeaders());
            String userAgent = request.getHeader(ApiPathConstant.HEADER_USER_AGENT);
            String visitorHeader = request.getHeader(ApiPathConstant.HEADER_VISITOR_ID);
            String trimmedVisitor = visitorHeader != null ? visitorHeader.trim() : null;
            String visitorId = (trimmedVisitor != null && VISITOR_ID_REGEX.matcher(trimmedVisitor).matches())
                    ? trimmedVisitor
                    : hashVisitor(ip, userAgent);

            Long userId = null;
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
                userId = user.userId();
            }

            SiteAccessLogEntity entity = new SiteAccessLogEntity();
            entity.setVisitorId(visitorId);
            entity.setIpAddress(abbreviate(ip, AuthConstant.PASSWORD_MAX_LEN));
            entity.setUserId(userId);
            entity.setMethod(abbreviate(request.getMethod(), 16));
            entity.setPath(abbreviate(path, 255));
            entity.setStatusCode(response.getStatus());
            entity.setUserAgent(abbreviate(userAgent, 512));
            entity.setReferer(abbreviate(request.getHeader(ApiPathConstant.HEADER_REFERER), 512));
            entity.setDurationMs(durationMs);
            siteAccessLogMapper.insert(entity);
        } catch (Exception ex) {
            log.debug("记录访问日志跳过: {}", ex.getMessage());
        }
    }

    /**
     * 当请求未携带前端访客头时，根据 IP 与 User-Agent 生成脱敏访客哈希。
     *
     * @param ip 客户端 IP
     * @param ua 客户端 User-Agent
     * @return 匿名访客标识
     */
    private String hashVisitor(String ip, String ua) {
        String raw = (ip == null ? "" : ip) + AuthConstant.PAYLOAD_DELIM + (ua == null ? "" : ua);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(StandardCharsets.UTF_8));
            return ANON_PREFIX + HexFormat.of().formatHex(digest, 0, 12);
        } catch (NoSuchAlgorithmException ex) {
            return ANON_UNKNOWN;
        }
    }

    /**
     * 按数据库列宽上限安全截断字符串。
     *
     * @param value  原始文本
     * @param maxLen 最大允许长度
     * @return 截断后的文本
     */
    private String abbreviate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen);
    }
}
