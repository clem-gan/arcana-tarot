package com.gyp.tarot.controller;

import com.gyp.tarot.config.TarotAiGuardProperties;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.model.AuthResponse;
import com.gyp.tarot.model.EmailCodeRequest;
import com.gyp.tarot.model.EmailLoginRequest;
import com.gyp.tarot.model.LoginRequest;
import com.gyp.tarot.model.RegisterCodeRequest;
import com.gyp.tarot.model.RegisterCodeResponse;
import com.gyp.tarot.model.RegisterRequest;
import com.gyp.tarot.model.UserProfileView;
import com.gyp.tarot.security.AuthenticatedUser;
import com.gyp.tarot.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 用户认证接口控制器，提供基于 Redis 的注册验证码、注册、登录、当前用户查询与注销功能。
 */
@RestController
@RequestMapping(ApiPathConstant.API_AUTH_BASE)
public class AuthController {

    /**
     * 用户认证业务服务。
     */
    private final AuthService authService;

    /**
     * AI 防护与代理可信配置属性。
     */
    private final TarotAiGuardProperties aiGuardProperties;

    /**
     * 构造用户认证接口控制器。
     *
     * @param authService       用户认证业务服务
     * @param aiGuardProperties AI 防护与代理可信配置属性
     */
    public AuthController(AuthService authService, TarotAiGuardProperties aiGuardProperties) {
        this.authService = authService;
        this.aiGuardProperties = aiGuardProperties;
    }

    /**
     * 发送分用途（注册/登录）的 HTML 邮箱验证码并存入 Redis。
     *
     * @param request        邮箱验证码请求参数
     * @param servletRequest HTTP 请求对象
     * @return 验证码发送结果及有效期信息
     */
    @PostMapping(ApiPathConstant.AUTH_EMAIL_CODE)
    public RegisterCodeResponse sendEmailCode(
            @RequestBody EmailCodeRequest request,
            HttpServletRequest servletRequest
    ) {
        return authService.sendEmailCode(
                request,
                OracleController.extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders())
        );
    }

    /**
     * 发送注册验证码并存入 Redis（含重发冷却控制）。
     *
     * @param request        注册验证码请求参数
     * @param servletRequest HTTP 请求对象
     * @return 验证码发送结果及有效期信息
     */
    @PostMapping(ApiPathConstant.AUTH_REGISTER_CODE)
    public RegisterCodeResponse sendRegisterCode(
            @RequestBody RegisterCodeRequest request,
            HttpServletRequest servletRequest
    ) {
        return authService.sendRegisterCode(
                request,
                OracleController.extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders())
        );
    }

    /**
     * 注册新普通用户并签发 Redis 登录令牌。
     *
     * @param request        注册请求参数
     * @param servletRequest HTTP 请求对象
     * @return 登录令牌及用户资料响应
     */
    @PostMapping(ApiPathConstant.AUTH_REGISTER)
    public AuthResponse register(@RequestBody RegisterRequest request, HttpServletRequest servletRequest) {
        return authService.register(
                request,
                OracleController.extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders())
        );
    }

    /**
     * 用户登录，校验密码及 Redis 防爆破状态后签发令牌。
     *
     * @param request 账号密码登录请求参数
     * @return 登录令牌及用户资料响应
     */
    @PostMapping(ApiPathConstant.AUTH_LOGIN)
    public AuthResponse login(@RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /**
     * 通过邮箱验证码登录并签发 Redis 登录令牌。
     *
     * @param request 邮箱验证码登录请求参数
     * @return 登录令牌及用户资料响应
     */
    @PostMapping(ApiPathConstant.AUTH_LOGIN_EMAIL)
    public AuthResponse loginByEmail(@RequestBody EmailLoginRequest request) {
        return authService.loginByEmailCode(request);
    }

    /**
     * 注销当前登录会话，删除 Redis 中的 Bearer 令牌。
     *
     * @param authentication 当前 Spring Security 认证上下文
     * @return 注销结果映射
     */
    @PostMapping(ApiPathConstant.AUTH_LOGOUT)
    public Map<String, Object> logout(Authentication authentication) {
        String token = authentication != null && authentication.getCredentials() instanceof String s ? s : null;
        authService.logout(token);
        return Map.of(ApiPathConstant.KEY_LOGGED_OUT, true);
    }

    /**
     * 获取当前已登录用户的个人信息与角色。
     *
     * @param currentUser 当前已认证用户主体
     * @return 用户个人信息视图
     */
    @GetMapping(ApiPathConstant.AUTH_ME)
    public UserProfileView me(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return authService.getCurrentUser(currentUser.userId());
    }
}
