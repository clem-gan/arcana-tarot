package com.gyp.tarot.security;

import com.gyp.tarot.config.TarotAuthProperties;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.enums.AuthConstant;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

/**
 * 基于 Redis Bearer 令牌的无状态认证过滤器。
 */
@Component
public class RedisTokenAuthenticationFilter extends OncePerRequestFilter {

    /**
     * 认证状态存储接口。
     */
    private final AuthStore authStore;

    /**
     * 认证配置属性。
     */
    private final TarotAuthProperties authProperties;

    /**
     * 构造无状态令牌认证过滤器。
     *
     * @param authStore      认证状态存储
     * @param authProperties 认证配置属性
     */
    public RedisTokenAuthenticationFilter(AuthStore authStore, TarotAuthProperties authProperties) {
        this.authStore = authStore;
        this.authProperties = authProperties;
    }

    /**
     * 解析请求头中的 Bearer 令牌并向 {@link SecurityContextHolder} 写入已认证主体与角色权限。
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
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith(ApiPathConstant.BEARER_PREFIX)) {
            String token = authHeader.substring(ApiPathConstant.BEARER_PREFIX.length()).trim();
            if (!token.isEmpty()) {
                Duration slidingTtl = authProperties.isSlidingTtl()
                        ? Duration.ofHours(authProperties.getTokenTtlHours())
                        : null;
                authStore.getUserByToken(token, slidingTtl).ifPresent(user -> {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    user,
                                    token,
                                    List.of(new SimpleGrantedAuthority(AuthConstant.ROLE_PREFIX + user.role().name()))
                            );
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                });
            }
        }
        filterChain.doFilter(request, response);
    }
}
