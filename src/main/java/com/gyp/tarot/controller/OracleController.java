package com.gyp.tarot.controller;

import com.gyp.tarot.config.TarotAiGuardProperties;
import com.gyp.tarot.enums.AgentConstant;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.model.TarotChatRequest;
import com.gyp.tarot.model.TarotChatResponse;
import com.gyp.tarot.model.TarotReadingRequest;
import com.gyp.tarot.model.TarotReadingResponse;
import com.gyp.tarot.security.AuthenticatedUser;
import com.gyp.tarot.service.AiUsageGuardService;
import com.gyp.tarot.service.TarotReadingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 隐匿化 AI 解牌与多轮追问受保护控制器，要求登录认证并校验单次调用凭证 {@code X-Oracle-Ticket}。
 */
@RestController
@RequestMapping(ApiPathConstant.API_ORACLE_BASE)
public class OracleController {

    /**
     * 一次性 AI 调用凭证请求头名。
     */
    public static final String HEADER_ORACLE_TICKET = ApiPathConstant.HEADER_ORACLE_TICKET;

    /**
     * 塔罗 AI 占卜解读业务服务。
     */
    private final TarotReadingService tarotReadingService;

    /**
     * AI 接口安全防护与告警服务。
     */
    private final AiUsageGuardService aiUsageGuardService;

    /**
     * AI 防护配置属性。
     */
    private final TarotAiGuardProperties aiGuardProperties;

    /**
     * 构造隐匿化 AI 网关控制器。
     *
     * @param tarotReadingService 塔罗 AI 占卜解读业务服务
     * @param aiUsageGuardService AI 接口安全防护与告警服务
     * @param aiGuardProperties   AI 防护配置属性
     */
    public OracleController(
            TarotReadingService tarotReadingService,
            AiUsageGuardService aiUsageGuardService,
            TarotAiGuardProperties aiGuardProperties
    ) {
        this.tarotReadingService = tarotReadingService;
        this.aiUsageGuardService = aiUsageGuardService;
        this.aiGuardProperties = aiGuardProperties;
    }

    /**
     * 为当前已登录用户签发一次性 AI 调用凭证（60 秒有效，用完即焚）。
     *
     * @param currentUser    当前已认证用户主体
     * @param servletRequest HTTP 请求对象
     * @return 包含一次性凭证与有效期的响应映射
     */
    @GetMapping(ApiPathConstant.ORACLE_TICKET)
    public Map<String, Object> issueTicket(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            HttpServletRequest servletRequest
    ) {
        String ticket = aiUsageGuardService.issueOracleTicket(
                currentUser.userId(),
                extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders())
        );
        return Map.of(
                ApiPathConstant.KEY_TICKET, ticket,
                ApiPathConstant.KEY_EXPIRES_IN_SECONDS, aiGuardProperties.getTicketTtlSeconds()
        );
    }

    /**
     * 受单次凭证与频控保护的 AI 塔罗占卜解牌入口（全牌阵均需登录）。
     *
     * @param currentUser     当前已认证用户主体
     * @param request         占卜请求参数
     * @param headerSessionId 请求头中可选的会话 ID
     * @param oracleTicket    一次性调用凭证请求头
     * @param servletRequest  HTTP 请求对象
     * @return 占卜抽牌与 AI 解读结果
     */
    @PostMapping(ApiPathConstant.ORACLE_INVOKE)
    public TarotReadingResponse invoke(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody TarotReadingRequest request,
            @RequestHeader(value = AgentConstant.HEADER_SESSION_ID, required = false) String headerSessionId,
            @RequestHeader(value = HEADER_ORACLE_TICKET, required = false) String oracleTicket,
            HttpServletRequest servletRequest
    ) {
        String clientIp = extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders());
        String endpoint = ApiPathConstant.FULL_ORACLE_INVOKE;
        aiUsageGuardService.verifyAndConsumeTicket(currentUser, oracleTicket, clientIp, endpoint);
        return tarotReadingService.readForUser(request, headerSessionId, currentUser, clientIp, endpoint);
    }

    /**
     * 受单次凭证与频控保护的 AI 多轮追问入口。
     *
     * @param currentUser     当前已认证用户主体
     * @param request         多轮追问请求参数
     * @param headerSessionId 请求头中可选的会话 ID
     * @param oracleTicket    一次性调用凭证请求头
     * @param servletRequest  HTTP 请求对象
     * @return AI 多轮追问回复
     */
    @PostMapping(ApiPathConstant.ORACLE_CONTINUE)
    public TarotChatResponse continueChat(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody TarotChatRequest request,
            @RequestHeader(value = AgentConstant.HEADER_SESSION_ID, required = false) String headerSessionId,
            @RequestHeader(value = HEADER_ORACLE_TICKET, required = false) String oracleTicket,
            HttpServletRequest servletRequest
    ) {
        String clientIp = extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders());
        String endpoint = ApiPathConstant.FULL_ORACLE_CONTINUE;
        aiUsageGuardService.verifyAndConsumeTicket(currentUser, oracleTicket, clientIp, endpoint);
        return tarotReadingService.chatForUser(request, headerSessionId, currentUser, clientIp, endpoint);
    }

    /**
     * 提取客户端 IP（默认不信任代理转发头，仅在直接连接可信反向代理时读取 {@code X-Forwarded-For} / {@code X-Real-IP}）。
     *
     * @param request HTTP 请求对象
     * @return 客户端 IP 字符串，请求为空时返回空串
     */
    public static String extractClientIp(HttpServletRequest request) {
        return extractClientIp(request, false);
    }

    /**
     * 按配置提取真实客户端 IP。
     *
     * @param request           HTTP 请求对象
     * @param trustProxyHeaders 是否信任反向代理传入的转发请求头
     * @return 客户端 IP 字符串，请求为空时返回空串
     */
    public static String extractClientIp(HttpServletRequest request, boolean trustProxyHeaders) {
        if (request == null) {
            return "";
        }
        if (trustProxyHeaders) {
            String xff = request.getHeader(ApiPathConstant.HEADER_X_FORWARDED_FOR);
            if (xff != null && !xff.isBlank()) {
                int comma = xff.indexOf(',');
                return (comma > 0 ? xff.substring(0, comma) : xff).trim();
            }
            String realIp = request.getHeader(ApiPathConstant.HEADER_X_REAL_IP);
            if (realIp != null && !realIp.isBlank()) {
                return realIp.trim();
            }
        }
        return request.getRemoteAddr();
    }
}
