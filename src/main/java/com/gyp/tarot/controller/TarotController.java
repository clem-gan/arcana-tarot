package com.gyp.tarot.controller;

import com.gyp.tarot.config.TarotAiGuardProperties;
import com.gyp.tarot.enums.AgentConstant;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.enums.ArcanaType;
import com.gyp.tarot.enums.DeckScope;
import com.gyp.tarot.model.DailySingleDrawStatusView;
import com.gyp.tarot.model.PageResponse;
import com.gyp.tarot.model.TarotCard;
import com.gyp.tarot.model.TarotCardDetailView;
import com.gyp.tarot.model.TarotChatRequest;
import com.gyp.tarot.model.TarotChatResponse;
import com.gyp.tarot.model.TarotKnowledgeChunkView;
import com.gyp.tarot.model.TarotKnowledgeDocView;
import com.gyp.tarot.model.TarotReadingRequest;
import com.gyp.tarot.model.TarotReadingResponse;
import com.gyp.tarot.model.TarotSessionDetailView;
import com.gyp.tarot.model.TarotSessionSummaryView;
import com.gyp.tarot.model.TarotSpreadView;
import com.gyp.tarot.security.AuthenticatedUser;
import com.gyp.tarot.service.AntiCrawlerService;
import com.gyp.tarot.service.DailySingleDrawService;
import com.gyp.tarot.service.TarotDeckService;
import com.gyp.tarot.service.TarotKnowledgeService;
import com.gyp.tarot.service.TarotReadingService;
import com.gyp.tarot.service.TarotSpreadService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * 塔罗占卜 REST 接口控制器，对外提供牌库浏览、牌阵查询、离线抽牌、AI 解牌及多轮会话管理接口。
 */
@RestController
@RequestMapping(ApiPathConstant.API_TAROT_BASE)
public class TarotController {

    /**
     * 塔罗牌组与随机抽牌服务。
     */
    private final TarotDeckService tarotDeckService;

    /**
     * 塔罗牌义 RAG 知识库服务。
     */
    private final TarotKnowledgeService tarotKnowledgeService;

    /**
     * 塔罗 AI 占卜解读业务服务。
     */
    private final TarotReadingService tarotReadingService;

    /**
     * 塔罗牌阵定义查询服务。
     */
    private final TarotSpreadService tarotSpreadService;

    /**
     * AI 防护配置属性。
     */
    private final TarotAiGuardProperties aiGuardProperties;

    /**
     * 每日单牌配额与结果缓存服务。
     */
    private final DailySingleDrawService dailySingleDrawService;

    /**
     * 反爬虫与设备指纹解析服务。
     */
    private final AntiCrawlerService antiCrawlerService;

    /**
     * 构造塔罗占卜 REST 接口控制器。
     *
     * @param tarotDeckService       塔罗牌组与随机抽牌服务
     * @param tarotKnowledgeService  塔罗牌义 RAG 知识库服务
     * @param tarotReadingService    塔罗 AI 占卜解读业务服务
     * @param tarotSpreadService     塔罗牌阵定义查询服务
     * @param aiGuardProperties      AI 防护配置属性
     * @param dailySingleDrawService 每日单牌配额服务
     * @param antiCrawlerService     反爬虫与设备指纹服务
     */
    public TarotController(
            TarotDeckService tarotDeckService,
            TarotKnowledgeService tarotKnowledgeService,
            TarotReadingService tarotReadingService,
            TarotSpreadService tarotSpreadService,
            TarotAiGuardProperties aiGuardProperties,
            DailySingleDrawService dailySingleDrawService,
            AntiCrawlerService antiCrawlerService
    ) {
        this.tarotDeckService = tarotDeckService;
        this.tarotKnowledgeService = tarotKnowledgeService;
        this.tarotReadingService = tarotReadingService;
        this.tarotSpreadService = tarotSpreadService;
        this.aiGuardProperties = aiGuardProperties;
        this.dailySingleDrawService = dailySingleDrawService;
        this.antiCrawlerService = antiCrawlerService;
    }

    /**
     * 离线抽牌接口（公开接口，不调用大模型）；抽取单牌（{@code count=1}）每天限抽一次。
     *
     * @param count          抽取张数
     * @param scope          牌组抽取范围
     * @param currentUser    当前已认证用户（游客为 {@code null}）
     * @param servletRequest HTTP 请求对象
     * @return 抽取出的塔罗牌列表
     */
    @GetMapping(ApiPathConstant.TAROT_DRAW)
    public List<TarotCard> draw(
            @RequestParam(defaultValue = AgentConstant.DEFAULT_CARD_COUNT_PARAM) int count,
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_DECK_SCOPE_PARAM) DeckScope scope,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            HttpServletRequest servletRequest
    ) {
        if (count == AgentConstant.MIN_CARD_COUNT) {
            String clientIp = OracleController.extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders());
            String deviceId = antiCrawlerService.resolvePrimaryDeviceId(servletRequest, clientIp);
            return dailySingleDrawService.drawDailySingleCard(scope, currentUser, clientIp, deviceId);
        }
        return tarotDeckService.drawCards(count, scope);
    }

    /**
     * 查询当前用户或游客（按设备标识 + 来源 IP）今日离线单牌的抽取状态及牌面快照（公开接口）。
     *
     * @param currentUser    当前已认证用户（游客为 {@code null}）
     * @param servletRequest HTTP 请求对象
     * @return 今日单牌抽取状态视图
     */
    @GetMapping(ApiPathConstant.TAROT_DRAW_DAILY)
    public DailySingleDrawStatusView dailySingleDrawStatus(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            HttpServletRequest servletRequest
    ) {
        String clientIp = OracleController.extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders());
        String deviceId = antiCrawlerService.resolvePrimaryDeviceId(servletRequest, clientIp);
        return dailySingleDrawService.getTodayStatus(currentUser, clientIp, deviceId);
    }

    /**
     * 查询数据库中的全套 78 张塔罗牌元数据，可按阿卡纳类型筛选（公开接口）。
     *
     * @param arcanaType 可选的阿卡纳类型过滤条件
     * @return 塔罗牌元数据详情列表
     */
    @GetMapping(ApiPathConstant.TAROT_CARDS)
    public List<TarotCardDetailView> cards(@RequestParam(required = false) ArcanaType arcanaType) {
        return tarotDeckService.getAllCards(arcanaType);
    }

    /**
     * 查询所有已启用的塔罗牌阵及其牌位定义（公开接口）。
     *
     * @return 启用牌阵详情列表
     */
    @GetMapping(ApiPathConstant.TAROT_SPREADS)
    public List<TarotSpreadView> spreads() {
        return tarotSpreadService.listEnabledSpreads();
    }

    /**
     * 根据牌阵编码查询单个启用的牌阵详情及其牌位定义（公开接口）。
     *
     * @param code 牌阵编码
     * @return 牌阵详情视图
     */
    @GetMapping(ApiPathConstant.TAROT_SPREAD_BY_CODE)
    public TarotSpreadView spread(@PathVariable String code) {
        return tarotSpreadService.getSpreadByCode(code);
    }

    /**
     * 按牌编码查询单张塔罗牌的深度知识库解析文档（公开接口）。
     *
     * @param code 塔罗牌编码
     * @return 深度牌义知识文档视图
     */
    @GetMapping(ApiPathConstant.TAROT_KNOWLEDGE_CARD)
    public TarotKnowledgeDocView cardKnowledge(@PathVariable String code) {
        return tarotKnowledgeService.getCardKnowledge(code);
    }

    /**
     * 按 {@code rag_doc_key}（支持含斜杠路径，如牌面文档或指南文档）查询知识文档详情（公开接口）。
     *
     * @param key 知识文档键或牌面编码
     * @return 深度牌义或指南知识文档视图
     */
    @GetMapping(ApiPathConstant.TAROT_KNOWLEDGE_DOC)
    public TarotKnowledgeDocView knowledgeByKey(@RequestParam String key) {
        return tarotKnowledgeService.getCardKnowledge(key);
    }

    /**
     * 基于 AgentScope RAG 知识库检索牌义与解牌指南片段（公开接口）。
     *
     * @param query 检索查询文本
     * @param limit 最大返回分片数
     * @return 命中的知识分片列表
     */
    @GetMapping(ApiPathConstant.TAROT_KNOWLEDGE_SEARCH)
    public List<TarotKnowledgeChunkView> searchKnowledge(
            @RequestParam String query,
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_KNOWLEDGE_LIMIT_PARAM) int limit
    ) {
        return tarotKnowledgeService.search(query, limit);
    }

    /**
     * AI 塔罗占卜解读接口（生产开启隐匿保护后返回 404，统一由 {@code /api/v1/arcana/oracle/invoke} 承接）。
     *
     * @param currentUser     当前已认证用户主体
     * @param request         占卜请求参数
     * @param headerSessionId 请求头中可选的会话 ID
     * @param servletRequest  HTTP 请求对象
     * @return 占卜抽牌与 AI 解读结果
     */
    @PostMapping(ApiPathConstant.TAROT_READING)
    public TarotReadingResponse reading(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody TarotReadingRequest request,
            @RequestHeader(value = AgentConstant.HEADER_SESSION_ID, required = false) String headerSessionId,
            HttpServletRequest servletRequest
    ) {
        if (aiGuardProperties.isHideLegacyPaths()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, AiGuardConstant.ERROR_ENDPOINT_NOT_FOUND.getValue());
        }
        return tarotReadingService.readForUser(
                request,
                headerSessionId,
                currentUser,
                OracleController.extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders()),
                ApiPathConstant.FULL_TAROT_READING
        );
    }

    /**
     * 占卜会话多轮追问接口（生产开启隐匿保护后返回 404，统一由 {@code /api/v1/arcana/oracle/continue} 承接）。
     *
     * @param currentUser     当前已认证用户主体
     * @param request         多轮追问请求参数
     * @param headerSessionId 请求头中可选的会话 ID
     * @param servletRequest  HTTP 请求对象
     * @return AI 多轮追问回复
     */
    @PostMapping(ApiPathConstant.TAROT_CHAT)
    public TarotChatResponse chat(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestBody TarotChatRequest request,
            @RequestHeader(value = AgentConstant.HEADER_SESSION_ID, required = false) String headerSessionId,
            HttpServletRequest servletRequest
    ) {
        if (aiGuardProperties.isHideLegacyPaths()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, AiGuardConstant.ERROR_ENDPOINT_NOT_FOUND.getValue());
        }
        return tarotReadingService.chatForUser(
                request,
                headerSessionId,
                currentUser,
                OracleController.extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders()),
                ApiPathConstant.FULL_TAROT_CHAT
        );
    }

    /**
     * 分页查询当前登录用户的个人历史占卜会话列表。
     *
     * @param currentUser 当前已认证用户主体
     * @param page        页码（从 1 开始）
     * @param size        每页条数
     * @return 个人占卜会话分页结果
     */
    @GetMapping(ApiPathConstant.TAROT_SESSIONS)
    public PageResponse<TarotSessionSummaryView> mySessions(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_PARAM) long page,
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_SIZE_PARAM) long size
    ) {
        return tarotReadingService.listUserSessions(currentUser.userId(), page, size);
    }

    /**
     * 查询指定占卜会话的完整详情（仅会话本人或管理员可查看）。
     *
     * @param currentUser 当前已认证用户主体
     * @param sessionId   占卜会话 ID
     * @return 占卜会话详情（含抽牌与完整对话记录）
     */
    @GetMapping(ApiPathConstant.TAROT_SESSION_BY_ID)
    public TarotSessionDetailView sessionDetail(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String sessionId
    ) {
        return tarotReadingService.getSessionDetail(sessionId, currentUser);
    }

    /**
     * 清理指定占卜会话的状态缓存与持久化记录（仅会话本人或管理员可清理）。
     *
     * @param currentUser 当前已认证用户主体
     * @param sessionId   占卜会话 ID
     * @return 会话清理确认映射
     */
    @DeleteMapping(ApiPathConstant.TAROT_SESSION_BY_ID)
    public Map<String, Object> clearSession(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable String sessionId
    ) {
        tarotReadingService.clearSession(sessionId, currentUser);
        return Map.of(
                ApiPathConstant.KEY_SESSION_ID, sessionId,
                ApiPathConstant.KEY_DELETED, true
        );
    }
}
