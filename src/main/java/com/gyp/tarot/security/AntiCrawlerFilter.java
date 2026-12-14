package com.gyp.tarot.security;

import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.enums.UserRole;
import com.gyp.tarot.service.AntiCrawlerService;
import com.gyp.tarot.service.AntiCrawlerService.CheckResult;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 全局反爬虫与 IP/设备黑名单拦截过滤器，运行于认证过滤器之后、访问统计之前。
 */
@Component
public class AntiCrawlerFilter extends OncePerRequestFilter {

    /**
     * 反爬虫检测与黑名单服务。
     */
    private final AntiCrawlerService antiCrawlerService;

    /**
     * 构造反爬虫与黑名单过滤器。
     *
     * @param antiCrawlerService 反爬虫检测与黑名单服务
     */
    public AntiCrawlerFilter(AntiCrawlerService antiCrawlerService) {
        this.antiCrawlerService = antiCrawlerService;
    }

    /**
     * 校验非管理员与非静态豁免请求，命中黑名单或爬虫规则时直接返回 HTTP 403 JSON 错误。
     *
     * @param request     HTTP 请求对象
     * @param response    HTTP 响应对象
     * @param filterChain Servlet 过滤链
     * @throws ServletException Servlet 异常
     * @throws IOException      IO 异常
     */
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (shouldSkip(path) || isCurrentUserAdmin()) {
            filterChain.doFilter(request, response);
            return;
        }

        CheckResult result = antiCrawlerService.inspectRequest(request);
        if (!result.allowed()) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            String msg = result.errorMessage() != null ? result.errorMessage() : "";
            response.getWriter().write(AuthConstant.JSON_ERROR_FORMAT.formatted(msg.replace("\"", "\\\"")));
            return;
        }
        filterChain.doFilter(request, response);
    }

    /**
     * 判断请求路径是否豁免反爬虫频控（健康检查、后台门户及静态样式脚本资源）。
     *
     * @param path 请求 URI 路径
     * @return {@code true} 表示跳过检测
     */
    private boolean shouldSkip(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        return path.equals(ApiPathConstant.API_HEALTH)
                || path.equals(ApiPathConstant.ERROR_PATH)
                || path.equals(ApiPathConstant.PAGE_ADMIN)
                || path.equals(ApiPathConstant.PAGE_ADMIN_HTML)
                || path.startsWith(ApiPathConstant.PREFIX_CSS)
                || path.startsWith(ApiPathConstant.PREFIX_JS)
                || path.equals(ApiPathConstant.STATIC_FAVICON);
    }

    /**
     * 检查当前安全上下文是否已认证为管理员账号，防止管理员自身在后台被误拦截。
     *
     * @return {@code true} 表示当前请求由管理员发起
     */
    private boolean isCurrentUserAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null
                && auth.getPrincipal() instanceof AuthenticatedUser user
                && user.role() == UserRole.ADMIN;
    }
}
