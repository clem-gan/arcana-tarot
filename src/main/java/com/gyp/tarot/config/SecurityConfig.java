package com.gyp.tarot.config;

import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.enums.UserRole;
import com.gyp.tarot.security.AntiCrawlerFilter;
import com.gyp.tarot.security.RedisTokenAuthenticationFilter;
import com.gyp.tarot.security.SiteAccessTrackingFilter;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Spring Security 安全配置类，配置基于 Redis 令牌的无状态认证、网站访问统计挂载及普通用户/管理员 RBAC 鉴权规则。
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties({
        TarotAuthProperties.class,
        TarotMailProperties.class,
        TarotAiGuardProperties.class,
        TarotAntiCrawlerProperties.class
})
public class SecurityConfig {

    /**
     * 注册 BCrypt 密码编码器。
     *
     * @return {@link BCryptPasswordEncoder} 实例
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 禁止 Servlet 容器在安全链之外重复自动挂载 {@link RedisTokenAuthenticationFilter}，
     * 确保令牌认证仅在 Spring Security 过滤链中执行一次。
     *
     * @param filter Bearer 令牌认证过滤器
     * @return 已禁用的自动注册器包装对象
     */
    @Bean
    public FilterRegistrationBean<RedisTokenAuthenticationFilter> disableAutoTokenFilter(
            RedisTokenAuthenticationFilter filter
    ) {
        FilterRegistrationBean<RedisTokenAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    /**
     * 禁止 Servlet 容器在安全链之外重复自动挂载 {@link AntiCrawlerFilter}，
     * 确保其仅在 {@link RedisTokenAuthenticationFilter} 解析身份之后按顺序执行一次。
     *
     * @param filter 反爬虫与黑名单过滤器
     * @return 已禁用的自动注册器包装对象
     */
    @Bean
    public FilterRegistrationBean<AntiCrawlerFilter> disableAutoAntiCrawlerFilter(AntiCrawlerFilter filter) {
        FilterRegistrationBean<AntiCrawlerFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    /**
     * 禁止 Servlet 容器在安全链之外重复自动挂载 {@link SiteAccessTrackingFilter}，
     * 确保其仅在 {@link RedisTokenAuthenticationFilter} 解析出登录用户后再执行。
     *
     * @param filter 网站访问追踪过滤器
     * @return 已禁用的自动注册器包装对象
     */
    @Bean
    public FilterRegistrationBean<SiteAccessTrackingFilter> disableAutoTrackingFilter(SiteAccessTrackingFilter filter) {
        FilterRegistrationBean<SiteAccessTrackingFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    /**
     * 配置无状态安全过滤链：开放前台页面、公共牌库/知识库及认证入口，保护隐匿 AI 接口、会话接口并限制后台仅管理员访问。
     *
     * @param http                     Spring Security HTTP 构建器
     * @param tokenFilter              Redis Bearer 令牌解析过滤器
     * @param antiCrawlerFilter        反爬虫与黑名单过滤器
     * @param siteAccessTrackingFilter 网站访问统计过滤器
     * @return 构建完成的 {@link SecurityFilterChain}
     * @throws Exception 安全过滤链构建异常
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            RedisTokenAuthenticationFilter tokenFilter,
            AntiCrawlerFilter antiCrawlerFilter,
            SiteAccessTrackingFilter siteAccessTrackingFilter
    ) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                writeJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, AuthConstant.ERROR_UNAUTHORIZED.getValue()))
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                writeJsonError(response, HttpServletResponse.SC_FORBIDDEN, AuthConstant.ERROR_ADMIN_REQUIRED.getValue()))
                )
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
                        .requestMatchers(ApiPathConstant.API_HEALTH, ApiPathConstant.ERROR_PATH).permitAll()
                        .requestMatchers(HttpMethod.GET,
                                ApiPathConstant.PAGE_ROOT,
                                ApiPathConstant.PAGE_INDEX,
                                ApiPathConstant.PAGE_ADMIN,
                                ApiPathConstant.PAGE_ADMIN_HTML,
                                ApiPathConstant.STATIC_CSS_WILDCARD,
                                ApiPathConstant.STATIC_JS_WILDCARD,
                                ApiPathConstant.STATIC_FAVICON
                        ).permitAll()
                        .requestMatchers(
                                ApiPathConstant.FULL_AUTH_REGISTER,
                                ApiPathConstant.FULL_AUTH_REGISTER_CODE,
                                ApiPathConstant.FULL_AUTH_EMAIL_CODE,
                                ApiPathConstant.FULL_AUTH_LOGIN,
                                ApiPathConstant.FULL_AUTH_LOGIN_EMAIL
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET,
                                ApiPathConstant.FULL_TAROT_CARDS,
                                ApiPathConstant.FULL_TAROT_SPREADS,
                                ApiPathConstant.FULL_TAROT_SPREADS_WILDCARD,
                                ApiPathConstant.FULL_TAROT_DRAW,
                                ApiPathConstant.FULL_TAROT_DRAW_DAILY,
                                ApiPathConstant.FULL_TAROT_KNOWLEDGE_WILDCARD
                        ).permitAll()
                        .requestMatchers(ApiPathConstant.API_ADMIN_WILDCARD).hasRole(UserRole.ADMIN.name())
                        .requestMatchers(ApiPathConstant.FULL_AUTH_ME, ApiPathConstant.FULL_AUTH_LOGOUT).authenticated()
                        .requestMatchers(ApiPathConstant.API_ORACLE_WILDCARD).authenticated()
                        .requestMatchers(
                                ApiPathConstant.FULL_TAROT_READING,
                                ApiPathConstant.FULL_TAROT_CHAT,
                                ApiPathConstant.FULL_TAROT_SESSIONS,
                                ApiPathConstant.FULL_TAROT_SESSIONS_WILDCARD
                        ).authenticated()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(tokenFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(antiCrawlerFilter, RedisTokenAuthenticationFilter.class)
                .addFilterAfter(siteAccessTrackingFilter, AntiCrawlerFilter.class)
                .build();
    }

    /**
     * 向 HTTP 响应写入统一 UTF-8 JSON 格式错误信息。
     *
     * @param response HTTP 响应对象
     * @param status   HTTP 状态码
     * @param message  错误提示文本
     * @throws IOException IO 写入异常
     */
    private void writeJsonError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(AuthConstant.JSON_ERROR_FORMAT.formatted(message.replace("\"", "\\\"")));
    }
}
