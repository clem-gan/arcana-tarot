package com.gyp.tarot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gyp.tarot.entity.TarotCardEntity;
import com.gyp.tarot.entity.TarotSessionCardEntity;
import com.gyp.tarot.entity.TarotSessionEntity;
import com.gyp.tarot.entity.TarotSessionMessageEntity;
import com.gyp.tarot.entity.TarotSpreadEntity;
import com.gyp.tarot.entity.TarotSpreadPositionEntity;
import com.gyp.tarot.enums.AgentConstant;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.enums.DeckScope;
import com.gyp.tarot.enums.MessageRole;
import com.gyp.tarot.enums.RagConstant;
import com.gyp.tarot.enums.SessionStatus;
import com.gyp.tarot.mapper.TarotCardMapper;
import com.gyp.tarot.mapper.TarotSessionCardMapper;
import com.gyp.tarot.mapper.TarotSessionMapper;
import com.gyp.tarot.mapper.TarotSessionMessageMapper;
import com.gyp.tarot.mapper.TarotSpreadMapper;
import com.gyp.tarot.mapper.TarotSpreadPositionMapper;
import com.gyp.tarot.mapper.UserMapper;
import com.gyp.tarot.model.PageResponse;
import com.gyp.tarot.model.TarotCard;
import com.gyp.tarot.model.TarotChatRequest;
import com.gyp.tarot.model.TarotChatResponse;
import com.gyp.tarot.model.TarotReadingRequest;
import com.gyp.tarot.model.TarotReadingResponse;
import com.gyp.tarot.model.TarotSessionCardView;
import com.gyp.tarot.model.TarotSessionDetailView;
import com.gyp.tarot.model.TarotSessionMessageView;
import com.gyp.tarot.model.TarotSessionSummaryView;
import com.gyp.tarot.security.AuthenticatedUser;
import com.gyp.tarot.service.TarotDeckService.DrawnCard;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.event.AgentResultEvent;
import io.agentscope.core.event.ModelCallEndEvent;
import io.agentscope.core.event.TextBlockDeltaEvent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.model.ChatUsage;
import io.agentscope.core.state.AgentStateStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 塔罗占卜核心业务服务，基于 AgentScope {@link ReActAgent} 与 {@link AgentStateStore}
 * 实现按 {@code (userId, sessionId)} 隔离的多轮解牌对话与业务记录持久化。
 */
@Service
public class TarotReadingService {

    /**
     * 日志记录器。
     */
    private static final Logger log = LoggerFactory.getLogger(TarotReadingService.class);

    /**
     * SSE 流式响应超时时间（毫秒）。
     */
    private static final long SSE_TIMEOUT_MS = 180_000L;

    /**
     * 塔罗抽牌与牌库服务。
     */
    private final TarotDeckService tarotDeckService;

    /**
     * RAG 牌面深度知识库服务。
     */
    private final TarotKnowledgeService tarotKnowledgeService;

    /**
     * AI 频控、凭证与 Token 防护服务。
     */
    private final AiUsageGuardService aiUsageGuardService;

    /**
     * AgentScope 多轮推演智能体。
     */
    private final ReActAgent tarotAgent;

    /**
     * AgentScope 会话状态持久化存储。
     */
    private final AgentStateStore agentStateStore;

    /**
     * 牌阵定义 Mapper。
     */
    private final TarotSpreadMapper spreadMapper;

    /**
     * 牌位定义 Mapper。
     */
    private final TarotSpreadPositionMapper spreadPositionMapper;

    /**
     * 塔罗牌元数据 Mapper。
     */
    private final TarotCardMapper cardMapper;

    /**
     * 占卜会话主表 Mapper。
     */
    private final TarotSessionMapper sessionMapper;

    /**
     * 会话抽牌明细 Mapper。
     */
    private final TarotSessionCardMapper sessionCardMapper;

    /**
     * 会话消息明细 Mapper。
     */
    private final TarotSessionMessageMapper sessionMessageMapper;

    /**
     * 用户表 Mapper。
     */
    private final UserMapper userMapper;

    /**
     * Spring 编程式事务模板。
     */
    private final TransactionTemplate transactionTemplate;

    /**
     * 每日单牌配额控制服务。
     */
    private final DailySingleDrawService dailySingleDrawService;

    /**
     * 构造塔罗占卜核心业务服务。
     *
     * @param tarotDeckService       抽牌服务
     * @param tarotKnowledgeService  RAG 知识库服务
     * @param aiUsageGuardService    AI 安全防护服务
     * @param tarotAgent             AgentScope 智能体
     * @param agentStateStore        智能体状态存储
     * @param spreadMapper           牌阵 Mapper
     * @param spreadPositionMapper   牌位 Mapper
     * @param cardMapper             塔罗牌 Mapper
     * @param sessionMapper          会话 Mapper
     * @param sessionCardMapper      抽牌明细 Mapper
     * @param sessionMessageMapper   会话消息 Mapper
     * @param userMapper             用户 Mapper
     * @param transactionTemplate    编程式事务模板
     * @param dailySingleDrawService 每日单牌配额服务
     */
    public TarotReadingService(
            TarotDeckService tarotDeckService,
            TarotKnowledgeService tarotKnowledgeService,
            AiUsageGuardService aiUsageGuardService,
            ReActAgent tarotAgent,
            AgentStateStore agentStateStore,
            TarotSpreadMapper spreadMapper,
            TarotSpreadPositionMapper spreadPositionMapper,
            TarotCardMapper cardMapper,
            TarotSessionMapper sessionMapper,
            TarotSessionCardMapper sessionCardMapper,
            TarotSessionMessageMapper sessionMessageMapper,
            UserMapper userMapper,
            TransactionTemplate transactionTemplate,
            DailySingleDrawService dailySingleDrawService
    ) {
        this.tarotDeckService = tarotDeckService;
        this.tarotKnowledgeService = tarotKnowledgeService;
        this.aiUsageGuardService = aiUsageGuardService;
        this.tarotAgent = tarotAgent;
        this.agentStateStore = agentStateStore;
        this.spreadMapper = spreadMapper;
        this.spreadPositionMapper = spreadPositionMapper;
        this.cardMapper = cardMapper;
        this.sessionMapper = sessionMapper;
        this.sessionCardMapper = sessionCardMapper;
        this.sessionMessageMapper = sessionMessageMapper;
        this.userMapper = userMapper;
        this.transactionTemplate = transactionTemplate;
        this.dailySingleDrawService = dailySingleDrawService;
    }

    /**
     * 兼容单参调用的占卜入口。
     *
     * @param request 占卜请求参数
     * @return 占卜解牌响应
     */
    public TarotReadingResponse read(TarotReadingRequest request) {
        return read(request, null, null);
    }

    /**
     * 已认证用户专用占卜入口，强制绑定当前登录用户的 {@code userId}。
     *
     * @param request         占卜请求参数
     * @param headerSessionId 请求头中的会话标识
     * @param currentUser     当前已认证用户
     * @return 占卜解牌响应
     */
    public TarotReadingResponse readForUser(
            TarotReadingRequest request,
            String headerSessionId,
            AuthenticatedUser currentUser
    ) {
        return readForUser(
                request,
                headerSessionId,
                currentUser,
                AiGuardConstant.SOURCE_INTERNAL,
                ApiPathConstant.FULL_TAROT_READING
        );
    }

    /**
     * 已认证用户占卜入口（附带来源 IP 与调用接口路径用于频控与 Token 告警）。
     *
     * @param request         占卜请求参数
     * @param headerSessionId 请求头中的会话标识
     * @param currentUser     当前已认证用户
     * @param clientIp        客户端 IP
     * @param endpoint        请求接口路径
     * @return 占卜解牌响应
     */
    public TarotReadingResponse readForUser(
            TarotReadingRequest request,
            String headerSessionId,
            AuthenticatedUser currentUser,
            String clientIp,
            String endpoint
    ) {
        if (request == null || request.question() == null || request.question().isBlank()) {
            throw new IllegalArgumentException(AgentConstant.ERROR_QUESTION_BLANK.getValue());
        }
        aiUsageGuardService.checkRateLimit(currentUser, clientIp, endpoint);
        String boundUserId = currentUser != null ? String.valueOf(currentUser.userId()) : null;
        TarotReadingRequest boundRequest = new TarotReadingRequest(
                request.question(),
                request.spreadType(),
                request.cardCount(),
                request.sessionId(),
                boundUserId
        );
        return readInternal(boundRequest, headerSessionId, boundUserId, currentUser, clientIp, endpoint);
    }

    /**
     * 执行一次完整的塔罗占卜：校验请求、解析牌阵、随机抽牌、按 {@code (userId, sessionId)}
     * 调用 AgentScope 解读并持久化会话、抽牌明细与首轮对话。
     *
     * @param request         占卜请求参数
     * @param headerSessionId 请求头会话 ID
     * @param headerUserId    请求头用户 ID
     * @return 占卜解牌响应
     */
    public TarotReadingResponse read(TarotReadingRequest request, String headerSessionId, String headerUserId) {
        return readInternal(request, headerSessionId, headerUserId, null, null, null);
    }

    /**
     * 内部占卜核心执行逻辑，支持可选的安全审计与 Token 统计。
     *
     * @param request         占卜请求
     * @param headerSessionId 请求头会话 ID
     * @param headerUserId    请求头用户 ID
     * @param guardUser       安全监控归属用户
     * @param clientIp        来源 IP
     * @param endpoint        接口路径
     * @return 占卜解牌响应
     */
    private TarotReadingResponse readInternal(
            TarotReadingRequest request,
            String headerSessionId,
            String headerUserId,
            AuthenticatedUser guardUser,
            String clientIp,
            String endpoint
    ) {
        PreparedReading prepared = prepareReading(request, headerSessionId, headerUserId, guardUser);
        long startNs = System.nanoTime();
        Msg reply;
        try {
            reply = tarotAgent.call(prepared.prompt(), prepared.runtimeContext()).block();
        } catch (RuntimeException ex) {
            if (prepared.acquiredDailyAiSingle() && guardUser != null) {
                dailySingleDrawService.releaseDailyAiSingleQuota(guardUser.userId());
            }
            throw ex;
        }
        long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
        String interpretation = extractText(reply);
        if (guardUser != null) {
            aiUsageGuardService.recordUsage(
                    guardUser,
                    clientIp,
                    endpoint,
                    reply != null ? reply.getChatUsage() : null,
                    prepared.prompt(),
                    interpretation,
                    durationMs
            );
        }

        persistReadingResult(prepared, interpretation);
        return new TarotReadingResponse(
                prepared.sessionId(),
                prepared.trimmedQuestion(),
                prepared.spreadLabel(),
                prepared.cards(),
                interpretation
        );
    }

    /**
     * 已认证用户流式占卜入口（SSE）：前置完成校验与抽牌并立即下发 {@code meta} 事件，
     * 随后逐块实时推送模型生成的 {@code delta} 文本与最终 {@code done} 落库汇总。
     *
     * @param request         占卜请求参数
     * @param headerSessionId 请求头会话 ID
     * @param currentUser     当前已认证用户
     * @param clientIp        客户端 IP
     * @param endpoint        请求接口路径
     * @return SSE 事件发射器
     */
    public SseEmitter streamReadForUser(
            TarotReadingRequest request,
            String headerSessionId,
            AuthenticatedUser currentUser,
            String clientIp,
            String endpoint
    ) {
        if (request == null || request.question() == null || request.question().isBlank()) {
            throw new IllegalArgumentException(AgentConstant.ERROR_QUESTION_BLANK.getValue());
        }
        aiUsageGuardService.checkRateLimit(currentUser, clientIp, endpoint);
        String boundUserId = currentUser != null ? String.valueOf(currentUser.userId()) : null;
        TarotReadingRequest boundRequest = new TarotReadingRequest(
                request.question(),
                request.spreadType(),
                request.cardCount(),
                request.sessionId(),
                boundUserId
        );
        PreparedReading prepared = prepareReading(boundRequest, headerSessionId, boundUserId, currentUser);

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        AtomicBoolean emitterClosed = new AtomicBoolean(false);
        AtomicReference<Disposable> subRef = new AtomicReference<>();
        emitter.onCompletion(() -> {
            emitterClosed.set(true);
            disposeQuietly(subRef.get());
        });
        emitter.onTimeout(() -> {
            emitterClosed.set(true);
            disposeQuietly(subRef.get());
            safeCompleteEmitter(emitter);
        });
        emitter.onError(ex -> {
            emitterClosed.set(true);
            disposeQuietly(subRef.get());
        });

        sendSseEvent(
                emitter,
                emitterClosed,
                subRef,
                ApiPathConstant.SSE_EVENT_META,
                Map.of(
                        ApiPathConstant.KEY_SESSION_ID, prepared.sessionId(),
                        "question", prepared.trimmedQuestion(),
                        "spreadType", prepared.spreadLabel(),
                        "cards", prepared.cards()
                )
        );

        StringBuilder accumulated = new StringBuilder();
        AtomicReference<ChatUsage> usageRef = new AtomicReference<>();
        AtomicReference<Msg> finalMsgRef = new AtomicReference<>();
        long startNs = System.nanoTime();

        Disposable disposable = tarotAgent.streamEvents(prepared.prompt(), prepared.runtimeContext())
                .subscribe(
                        event -> {
                            if (event instanceof TextBlockDeltaEvent deltaEvent) {
                                String delta = deltaEvent.getDelta();
                                if (delta != null && !delta.isEmpty()) {
                                    accumulated.append(delta);
                                    sendSseEvent(
                                            emitter,
                                            emitterClosed,
                                            subRef,
                                            ApiPathConstant.SSE_EVENT_DELTA,
                                            Map.of("delta", delta)
                                    );
                                }
                            } else if (event instanceof ModelCallEndEvent endEvent) {
                                if (endEvent.getUsage() != null) {
                                    usageRef.set(endEvent.getUsage());
                                }
                            } else if (event instanceof AgentResultEvent resultEvent) {
                                Msg resultMsg = resultEvent.getResult();
                                finalMsgRef.set(resultMsg);
                                if (usageRef.get() == null && resultMsg != null && resultMsg.getChatUsage() != null) {
                                    usageRef.set(resultMsg.getChatUsage());
                                }
                            }
                        },
                        err -> {
                            log.error("流式占卜生成异常: {}", err.getMessage(), err);
                            if (prepared.acquiredDailyAiSingle() && currentUser != null && accumulated.isEmpty()) {
                                dailySingleDrawService.releaseDailyAiSingleQuota(currentUser.userId());
                            }
                            if (!emitterClosed.get()) {
                                sendSseEvent(
                                        emitter,
                                        emitterClosed,
                                        subRef,
                                        ApiPathConstant.SSE_EVENT_ERROR,
                                        Map.of(AgentConstant.FIELD_ERROR, AiGuardConstant.ERROR_INTERNAL_STATE.getValue())
                                );
                                emitterClosed.set(true);
                                safeCompleteEmitter(emitter);
                            }
                        },
                        () -> {
                            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
                            String interpretation = !accumulated.isEmpty()
                                    ? accumulated.toString()
                                    : extractText(finalMsgRef.get());
                            ChatUsage usage = usageRef.get();
                            if (currentUser != null) {
                                aiUsageGuardService.recordUsage(
                                        currentUser,
                                        clientIp,
                                        endpoint,
                                        usage,
                                        prepared.prompt(),
                                        interpretation,
                                        durationMs
                                );
                            }
                            persistReadingResult(prepared, interpretation);
                            Map<String, Integer> usageMap = buildUsageSummary(
                                    usage,
                                    prepared.prompt(),
                                    interpretation
                            );
                            sendSseEvent(
                                    emitter,
                                    emitterClosed,
                                    subRef,
                                    ApiPathConstant.SSE_EVENT_DONE,
                                    Map.of(
                                            ApiPathConstant.KEY_SESSION_ID, prepared.sessionId(),
                                            "interpretation", interpretation,
                                            "usage", usageMap
                                    )
                            );
                            emitterClosed.set(true);
                            safeCompleteEmitter(emitter);
                        }
                );
        subRef.set(disposable);
        return emitter;
    }

    /**
     * 已认证用户发起多轮追问（校验会话归属权限后调用 AgentScope 延续记忆）。
     *
     * @param request         追问请求
     * @param headerSessionId 请求头会话 ID
     * @param currentUser     当前已认证用户
     * @return 追问回复响应
     */
    public TarotChatResponse chatForUser(
            TarotChatRequest request,
            String headerSessionId,
            AuthenticatedUser currentUser
    ) {
        return chatForUser(
                request,
                headerSessionId,
                currentUser,
                AiGuardConstant.SOURCE_INTERNAL,
                ApiPathConstant.FULL_TAROT_CHAT
        );
    }

    /**
     * 已认证用户多轮追问入口（附带来源 IP 与接口路径用于频控与 Token 告警）。
     *
     * @param request         追问请求
     * @param headerSessionId 请求头会话 ID
     * @param currentUser     当前已认证用户
     * @param clientIp        客户端 IP
     * @param endpoint        请求接口路径
     * @return 追问回复响应
     */
    public TarotChatResponse chatForUser(
            TarotChatRequest request,
            String headerSessionId,
            AuthenticatedUser currentUser,
            String clientIp,
            String endpoint
    ) {
        String sessionId = firstNonBlank(request != null ? request.sessionId() : null, headerSessionId);
        if (sessionId == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SESSION_ID_BLANK.getValue());
        }
        String message = request != null ? trimToNull(request.message()) : null;
        if (message == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_MESSAGE_BLANK.getValue());
        }
        if (message.length() > AgentConstant.MAX_CHAT_MESSAGE_LENGTH) {
            throw new IllegalArgumentException(
                    AgentConstant.ERROR_MESSAGE_TOO_LONG.getValue().formatted(AgentConstant.MAX_CHAT_MESSAGE_LENGTH)
            );
        }
        TarotSessionEntity session = findSessionOrThrow(sessionId);
        assertOwnership(session, currentUser);
        aiUsageGuardService.checkRateLimit(currentUser, clientIp, endpoint);

        String boundUserId = currentUser != null && session.getUserId() != null
                ? String.valueOf(session.getUserId())
                : (currentUser != null ? String.valueOf(currentUser.userId()) : null);
        TarotChatRequest boundRequest = new TarotChatRequest(
                sessionId,
                message,
                boundUserId
        );
        return chatInternal(boundRequest, sessionId, boundUserId, currentUser, clientIp, endpoint);
    }

    /**
     * 基于已有占卜会话继续多轮追问（不重抽牌，自动延续 AgentScope 会话记忆）。
     *
     * @param request         追问请求
     * @param headerSessionId 请求头会话 ID
     * @param headerUserId    请求头用户 ID
     * @return 追问回复响应
     */
    public TarotChatResponse chat(TarotChatRequest request, String headerSessionId, String headerUserId) {
        return chatInternal(request, headerSessionId, headerUserId, null, null, null);
    }

    /**
     * 内部多轮追问执行逻辑。
     *
     * @param request         追问请求
     * @param headerSessionId 请求头会话 ID
     * @param headerUserId    请求头用户 ID
     * @param guardUser       安全监控归属用户
     * @param clientIp        来源 IP
     * @param endpoint        接口路径
     * @return 追问回复响应
     */
    private TarotChatResponse chatInternal(
            TarotChatRequest request,
            String headerSessionId,
            String headerUserId,
            AuthenticatedUser guardUser,
            String clientIp,
            String endpoint
    ) {
        String sessionId = firstNonBlank(request != null ? request.sessionId() : null, headerSessionId);
        if (sessionId == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SESSION_ID_BLANK.getValue());
        }
        String message = request != null ? trimToNull(request.message()) : null;
        if (message == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_MESSAGE_BLANK.getValue());
        }
        if (message.length() > AgentConstant.MAX_CHAT_MESSAGE_LENGTH) {
            throw new IllegalArgumentException(
                    AgentConstant.ERROR_MESSAGE_TOO_LONG.getValue().formatted(AgentConstant.MAX_CHAT_MESSAGE_LENGTH)
            );
        }

        TarotSessionEntity session = findSessionOrThrow(sessionId);
        String agentUserId = resolveAgentUserId(
                request.userId(),
                headerUserId,
                session.getUserId() != null ? String.valueOf(session.getUserId()) : null
        );
        String aggregatedContextInput = guardUser != null ? buildChatContextForTokenEstimate(session.getId(), message) : message;

        RuntimeContext runtimeContext = RuntimeContext.builder()
                .userId(agentUserId)
                .sessionId(sessionId)
                .build();
        long startNs = System.nanoTime();
        Msg reply = tarotAgent.call(message, runtimeContext).block();
        long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
        String replyText = extractText(reply);
        if (guardUser != null) {
            aiUsageGuardService.recordUsage(
                    guardUser,
                    clientIp,
                    endpoint,
                    reply != null ? reply.getChatUsage() : null,
                    aggregatedContextInput,
                    replyText,
                    durationMs
            );
        }

        Integer roundNo = persistChatRound(session, message, replyText);
        return new TarotChatResponse(sessionId, roundNo, message, replyText);
    }

    /**
     * 已认证用户流式多轮追问入口（SSE），前置校验归属权限与频控并逐块下发追问回复。
     *
     * @param request         追问请求
     * @param headerSessionId 请求头会话 ID
     * @param currentUser     当前已认证用户
     * @param clientIp        客户端 IP
     * @param endpoint        请求接口路径
     * @return SSE 事件发射器
     */
    public SseEmitter streamChatForUser(
            TarotChatRequest request,
            String headerSessionId,
            AuthenticatedUser currentUser,
            String clientIp,
            String endpoint
    ) {
        String sessionId = firstNonBlank(request != null ? request.sessionId() : null, headerSessionId);
        if (sessionId == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SESSION_ID_BLANK.getValue());
        }
        String message = request != null ? trimToNull(request.message()) : null;
        if (message == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_MESSAGE_BLANK.getValue());
        }
        if (message.length() > AgentConstant.MAX_CHAT_MESSAGE_LENGTH) {
            throw new IllegalArgumentException(
                    AgentConstant.ERROR_MESSAGE_TOO_LONG.getValue().formatted(AgentConstant.MAX_CHAT_MESSAGE_LENGTH)
            );
        }
        TarotSessionEntity session = findSessionOrThrow(sessionId);
        assertOwnership(session, currentUser);
        aiUsageGuardService.checkRateLimit(currentUser, clientIp, endpoint);

        String agentUserId = currentUser != null && session.getUserId() != null
                ? String.valueOf(session.getUserId())
                : (currentUser != null ? String.valueOf(currentUser.userId()) : AgentConstant.DEFAULT_GUEST_USER_ID);
        String aggregatedContextInput = currentUser != null
                ? buildChatContextForTokenEstimate(session.getId(), message)
                : message;
        RuntimeContext runtimeContext = RuntimeContext.builder()
                .userId(agentUserId)
                .sessionId(sessionId)
                .build();

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        AtomicBoolean emitterClosed = new AtomicBoolean(false);
        AtomicReference<Disposable> subRef = new AtomicReference<>();
        emitter.onCompletion(() -> {
            emitterClosed.set(true);
            disposeQuietly(subRef.get());
        });
        emitter.onTimeout(() -> {
            emitterClosed.set(true);
            disposeQuietly(subRef.get());
            safeCompleteEmitter(emitter);
        });
        emitter.onError(ex -> {
            emitterClosed.set(true);
            disposeQuietly(subRef.get());
        });

        sendSseEvent(
                emitter,
                emitterClosed,
                subRef,
                ApiPathConstant.SSE_EVENT_META,
                Map.of(ApiPathConstant.KEY_SESSION_ID, sessionId)
        );

        StringBuilder accumulated = new StringBuilder();
        AtomicReference<ChatUsage> usageRef = new AtomicReference<>();
        AtomicReference<Msg> finalMsgRef = new AtomicReference<>();
        long startNs = System.nanoTime();

        Disposable disposable = tarotAgent.streamEvents(message, runtimeContext)
                .subscribe(
                        event -> {
                            if (event instanceof TextBlockDeltaEvent deltaEvent) {
                                String delta = deltaEvent.getDelta();
                                if (delta != null && !delta.isEmpty()) {
                                    accumulated.append(delta);
                                    sendSseEvent(
                                            emitter,
                                            emitterClosed,
                                            subRef,
                                            ApiPathConstant.SSE_EVENT_DELTA,
                                            Map.of("delta", delta)
                                    );
                                }
                            } else if (event instanceof ModelCallEndEvent endEvent) {
                                if (endEvent.getUsage() != null) {
                                    usageRef.set(endEvent.getUsage());
                                }
                            } else if (event instanceof AgentResultEvent resultEvent) {
                                Msg resultMsg = resultEvent.getResult();
                                finalMsgRef.set(resultMsg);
                                if (usageRef.get() == null && resultMsg != null && resultMsg.getChatUsage() != null) {
                                    usageRef.set(resultMsg.getChatUsage());
                                }
                            }
                        },
                        err -> {
                            log.error("流式追问生成异常: {}", err.getMessage(), err);
                            if (!emitterClosed.get()) {
                                sendSseEvent(
                                        emitter,
                                        emitterClosed,
                                        subRef,
                                        ApiPathConstant.SSE_EVENT_ERROR,
                                        Map.of(AgentConstant.FIELD_ERROR, AiGuardConstant.ERROR_INTERNAL_STATE.getValue())
                                );
                                emitterClosed.set(true);
                                safeCompleteEmitter(emitter);
                            }
                        },
                        () -> {
                            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
                            String replyText = !accumulated.isEmpty()
                                    ? accumulated.toString()
                                    : extractText(finalMsgRef.get());
                            ChatUsage usage = usageRef.get();
                            if (currentUser != null) {
                                aiUsageGuardService.recordUsage(
                                        currentUser,
                                        clientIp,
                                        endpoint,
                                        usage,
                                        aggregatedContextInput,
                                        replyText,
                                        durationMs
                                );
                            }
                            int roundNo = persistChatRound(session, message, replyText);
                            Map<String, Integer> usageMap = buildUsageSummary(
                                    usage,
                                    aggregatedContextInput,
                                    replyText
                            );
                            sendSseEvent(
                                    emitter,
                                    emitterClosed,
                                    subRef,
                                    ApiPathConstant.SSE_EVENT_DONE,
                                    Map.of(
                                            ApiPathConstant.KEY_SESSION_ID, sessionId,
                                            "roundNo", roundNo,
                                            "reply", replyText,
                                            "usage", usageMap
                                    )
                            );
                            emitterClosed.set(true);
                            safeCompleteEmitter(emitter);
                        }
                );
        subRef.set(disposable);
        return emitter;
    }

    /**
     * 分页查询指定用户的历史占卜会话列表。
     *
     * @param userId 用户主键 ID
     * @param page   页码
     * @param size   每页大小
     * @return 会话摘要分页列表
     */
    public PageResponse<TarotSessionSummaryView> listUserSessions(Long userId, long page, long size) {
        long safePage = Math.max(page, ApiPathConstant.MIN_PAGE);
        long safeSize = Math.min(Math.max(size, ApiPathConstant.MIN_PAGE_SIZE), ApiPathConstant.MAX_PAGE_SIZE);
        Page<TarotSessionEntity> result = sessionMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<TarotSessionEntity>()
                        .eq(TarotSessionEntity::getUserId, userId)
                        .orderByDesc(TarotSessionEntity::getId)
        );
        List<TarotSessionEntity> sessions = result.getRecords();
        Set<Long> spreadIds = sessions.stream()
                .map(TarotSessionEntity::getSpreadId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, TarotSpreadEntity> spreadMap = spreadIds.isEmpty()
                ? Map.of()
                : spreadMapper.selectByIds(spreadIds).stream()
                        .collect(Collectors.toMap(TarotSpreadEntity::getId, s -> s));

        List<TarotSessionSummaryView> views = sessions.stream()
                .map(s -> {
                    TarotSpreadEntity spread = s.getSpreadId() == null ? null : spreadMap.get(s.getSpreadId());
                    return new TarotSessionSummaryView(
                            s.getSessionId(),
                            s.getUserId(),
                            null,
                            null,
                            s.getQuestion(),
                            s.getSummary(),
                            spread != null ? spread.getCode() : null,
                            spread != null ? spread.getName() : null,
                            s.getStatus(),
                            s.getCreatedAt(),
                            s.getUpdatedAt()
                    );
                })
                .toList();
        return new PageResponse<>(result.getCurrent(), result.getSize(), result.getTotal(), views);
    }

    /**
     * 查询指定占卜会话详情（带当前用户归属权限校验，管理员可查看任意会话）。
     *
     * @param sessionId 会话外部唯一 ID
     * @param requester 发起请求的认证用户
     * @return 会话完整详情视图
     */
    public TarotSessionDetailView getSessionDetail(String sessionId, AuthenticatedUser requester) {
        String resolvedId = trimToNull(sessionId);
        if (resolvedId == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SESSION_ID_BLANK.getValue());
        }
        TarotSessionEntity session = findSessionOrThrow(resolvedId);
        assertOwnership(session, requester);
        boolean includeFullPrompt = requester == null || requester.isAdmin();
        return buildSessionDetailView(session, includeFullPrompt);
    }

    /**
     * 查询指定占卜会话的完整详情（内部及兼容测试调用）。
     *
     * @param sessionId 会话外部唯一 ID
     * @return 会话完整详情视图
     */
    public TarotSessionDetailView getSessionDetail(String sessionId) {
        String resolvedId = trimToNull(sessionId);
        if (resolvedId == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SESSION_ID_BLANK.getValue());
        }
        TarotSessionEntity session = findSessionOrThrow(resolvedId);
        return buildSessionDetailView(session, true);
    }

    /**
     * 清理指定会话（带当前用户归属权限校验，管理员可清理任意会话）。
     *
     * @param sessionId 会话外部唯一 ID
     * @param requester 发起请求的认证用户
     */
    public void clearSession(String sessionId, AuthenticatedUser requester) {
        String resolvedId = trimToNull(sessionId);
        if (resolvedId == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SESSION_ID_BLANK.getValue());
        }
        TarotSessionEntity session = findSessionOrThrow(resolvedId);
        assertOwnership(session, requester);
        String targetUserId = session.getUserId() != null
                ? String.valueOf(session.getUserId())
                : AgentConstant.DEFAULT_GUEST_USER_ID;
        clearSession(resolvedId, targetUserId);
    }

    /**
     * 清理指定会话在 AgentScope 状态缓存/持久化存储以及业务数据库中的全部记录。
     *
     * @param sessionId 会话外部唯一 ID
     * @param userId    用户标识
     */
    public void clearSession(String sessionId, String userId) {
        String resolvedId = trimToNull(sessionId);
        if (resolvedId == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SESSION_ID_BLANK.getValue());
        }
        TarotSessionEntity session = sessionMapper.selectOne(
                new LambdaQueryWrapper<TarotSessionEntity>().eq(TarotSessionEntity::getSessionId, resolvedId)
        );
        String agentUserId = resolveAgentUserId(
                userId,
                null,
                session != null && session.getUserId() != null ? String.valueOf(session.getUserId()) : null
        );

        tarotAgent.clearStateCache(agentUserId, resolvedId);
        agentStateStore.delete(agentUserId, resolvedId);

        if (session != null) {
            transactionTemplate.executeWithoutResult(status -> sessionMapper.deleteById(session.getId()));
        }
    }

    /**
     * 组装指定占卜会话的抽牌详情与历史消息列表视图，普通用户视角自动隐匿内部系统 RAG 提示词。
     *
     * @param session           占卜会话主记录实体
     * @param includeFullPrompt 是否保留首轮完整系统提示词与 RAG 注入文本
     * @return 会话完整详情视图
     */
    private TarotSessionDetailView buildSessionDetailView(TarotSessionEntity session, boolean includeFullPrompt) {
        TarotSpreadEntity spread = session.getSpreadId() == null
                ? null
                : spreadMapper.selectById(session.getSpreadId());

        List<TarotSessionCardEntity> sessionCards = sessionCardMapper.selectList(
                new LambdaQueryWrapper<TarotSessionCardEntity>()
                        .eq(TarotSessionCardEntity::getTarotSessionId, session.getId())
                        .orderByAsc(TarotSessionCardEntity::getPositionIndex)
        );
        Map<Long, TarotCardEntity> cardsById = loadCardsById(sessionCards);

        List<TarotSessionCardView> cardViews = sessionCards.stream()
                .map(sc -> {
                    TarotCardEntity card = cardsById.get(sc.getCardId());
                    return new TarotSessionCardView(
                            sc.getPositionIndex(),
                            sc.getPositionName(),
                            sc.getPositionMeaning(),
                            card != null ? card.getCardNumber() : -1,
                            card != null ? card.getCode() : null,
                            card != null ? card.getNameZh() : null,
                            card != null ? card.getNameEn() : null,
                            Boolean.TRUE.equals(sc.getReversed()),
                            sc.getKeywordsSnapshot()
                    );
                })
                .toList();

        List<TarotSessionMessageView> messageViews = sessionMessageMapper.selectList(
                        new LambdaQueryWrapper<TarotSessionMessageEntity>()
                                .eq(TarotSessionMessageEntity::getTarotSessionId, session.getId())
                                .orderByAsc(TarotSessionMessageEntity::getRoundNo)
                                .orderByAsc(TarotSessionMessageEntity::getId)
                ).stream()
                .map(msg -> {
                    String content = msg.getContent();
                    int roundNo = msg.getRoundNo() != null ? msg.getRoundNo() : 1;
                    if (!includeFullPrompt
                            && msg.getRole() == MessageRole.USER
                            && roundNo == 1
                            && content != null
                            && content.contains(RagConstant.PROMPT_RAG_SECTION_HEADER)) {
                        content = session.getQuestion();
                    }
                    return new TarotSessionMessageView(
                            msg.getRole(),
                            content,
                            roundNo,
                            msg.getCreatedAt()
                    );
                })
                .toList();

        return new TarotSessionDetailView(
                session.getSessionId(),
                session.getQuestion(),
                spread != null ? spread.getCode() : null,
                spread != null ? spread.getName() : null,
                session.getStatus(),
                session.getCreatedAt(),
                cardViews,
                messageViews
        );
    }

    /**
     * 汇总多轮追问时的系统提示词、历史对话与当前消息文本，用于准确估算 Token 消耗。
     *
     * @param tarotSessionId 会话数据库主键 ID
     * @param currentMessage 本轮用户追问文本
     * @return 用于 Token 估算的完整上下文文本
     */
    private String buildChatContextForTokenEstimate(Long tarotSessionId, String currentMessage) {
        StringBuilder sb = new StringBuilder(AgentConstant.TAROT_SYSTEM_PROMPT.getValue()).append('\n');
        List<TarotSessionMessageEntity> history = sessionMessageMapper.selectList(
                new LambdaQueryWrapper<TarotSessionMessageEntity>()
                        .eq(TarotSessionMessageEntity::getTarotSessionId, tarotSessionId)
                        .orderByAsc(TarotSessionMessageEntity::getRoundNo)
                        .orderByAsc(TarotSessionMessageEntity::getId)
        );
        for (TarotSessionMessageEntity item : history) {
            if (item.getContent() != null) {
                sb.append(item.getContent()).append('\n');
            }
        }
        sb.append(currentMessage);
        return sb.toString();
    }

    /**
     * 校验发起者是否为会话本人或管理员。
     *
     * @param session   会话实体
     * @param requester 当前认证用户
     */
    private void assertOwnership(TarotSessionEntity session, AuthenticatedUser requester) {
        if (requester == null || requester.isAdmin()) {
            return;
        }
        if (session.getUserId() == null || !Objects.equals(session.getUserId(), requester.userId())) {
            throw new AccessDeniedException(AuthConstant.ERROR_FORBIDDEN_SESSION.getValue());
        }
    }

    /**
     * 解析并校验新建占卜会话的唯一标识。
     *
     * @param bodySessionId   请求体传入的 sessionId
     * @param headerSessionId 请求头传入的 sessionId
     * @return 校验通过的新会话 ID
     */
    private String resolveNewSessionId(String bodySessionId, String headerSessionId) {
        String candidate = firstNonBlank(bodySessionId, headerSessionId);
        if (candidate == null) {
            return UUID.randomUUID().toString();
        }
        if (candidate.length() > AgentConstant.MAX_SESSION_ID_LENGTH) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SESSION_ID_TOO_LONG.getValue());
        }
        Long existingCount = sessionMapper.selectCount(
                new LambdaQueryWrapper<TarotSessionEntity>().eq(TarotSessionEntity::getSessionId, candidate)
        );
        if (existingCount != null && existingCount > 0) {
            throw new IllegalArgumentException(
                    AgentConstant.ERROR_SESSION_ALREADY_EXISTS.getValue().formatted(candidate)
            );
        }
        return candidate;
    }

    /**
     * 按优先级解析传入 AgentScope 的用户标识。
     *
     * @param bodyUserId     请求体用户标识
     * @param headerUserId   请求头用户标识
     * @param fallbackUserId 会话表已绑定的用户标识回退值
     * @return 解析后的用户标识
     */
    private String resolveAgentUserId(String bodyUserId, String headerUserId, String fallbackUserId) {
        String resolved = firstNonBlank(bodyUserId, headerUserId);
        if (resolved != null) {
            return resolved;
        }
        return fallbackUserId != null ? fallbackUserId : AgentConstant.DEFAULT_GUEST_USER_ID;
    }

    /**
     * 将字符串形式用户 ID 尝试映射为真实存在的数据库主键。
     *
     * @param agentUserId Agent 用户标识
     * @return 真实用户 ID 或 {@code null}
     */
    private Long resolveDbUserId(String agentUserId) {
        try {
            long parsedId = Long.parseLong(agentUserId);
            return userMapper.selectById(parsedId) != null ? parsedId : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /**
     * 根据牌阵编码（兼容历史别名）查询已启用的牌阵定义。
     *
     * @param requestedSpread 请求传入的牌阵编码
     * @return 牌阵实体或 {@code null}
     */
    private TarotSpreadEntity findEnabledSpread(String requestedSpread) {
        String lookupCode = AgentConstant.LEGACY_SPREAD_ALIAS.getValue().equalsIgnoreCase(requestedSpread)
                ? AgentConstant.DEFAULT_SPREAD_TYPE.getValue()
                : requestedSpread;
        return spreadMapper.selectOne(
                new LambdaQueryWrapper<TarotSpreadEntity>()
                        .eq(TarotSpreadEntity::getCode, lookupCode)
                        .eq(TarotSpreadEntity::getEnabled, true)
        );
    }

    /**
     * 按外部会话 ID 查询会话主记录，不存在时抛出异常。
     *
     * @param sessionId 会话唯一 ID
     * @return 会话实体
     */
    private TarotSessionEntity findSessionOrThrow(String sessionId) {
        TarotSessionEntity session = sessionMapper.selectOne(
                new LambdaQueryWrapper<TarotSessionEntity>().eq(TarotSessionEntity::getSessionId, sessionId)
        );
        if (session == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SESSION_NOT_FOUND.getValue().formatted(sessionId));
        }
        return session;
    }

    /**
     * 批量加载会话所抽塔罗牌的元数据实体映射。
     *
     * @param sessionCards 会话抽牌明细列表
     * @return 牌主键 ID 到牌实体的映射
     */
    private Map<Long, TarotCardEntity> loadCardsById(List<TarotSessionCardEntity> sessionCards) {
        if (sessionCards.isEmpty()) {
            return Map.of();
        }
        Set<Long> cardIds = sessionCards.stream()
                .map(TarotSessionCardEntity::getCardId)
                .collect(Collectors.toSet());
        return cardMapper.selectByIds(cardIds).stream()
                .collect(Collectors.toMap(TarotCardEntity::getId, c -> c));
    }

    /**
     * 向数据库插入一条占卜对话消息记录。
     *
     * @param tarotSessionId 会话内部主键 ID
     * @param role           消息角色
     * @param content        消息内容
     * @param roundNo        对话轮次号
     */
    private void insertMessage(Long tarotSessionId, MessageRole role, String content, int roundNo) {
        TarotSessionMessageEntity msg = new TarotSessionMessageEntity();
        msg.setTarotSessionId(tarotSessionId);
        msg.setRole(role);
        msg.setContent(content);
        msg.setRoundNo(roundNo);
        sessionMessageMapper.insert(msg);
    }

    /**
     * 构建发送给 AgentScope 的完整解牌提示词，并精确注入所抽每张牌的 RAG 深度解析文档。
     *
     * @param question    用户提问
     * @param spreadLabel 牌阵名称
     * @param cards       抽到的牌与正逆位列表
     * @param positions   牌位定义列表
     * @return 完整解牌提示词
     */
    private String buildPrompt(
            String question,
            String spreadLabel,
            List<DrawnCard> cards,
            List<TarotSpreadPositionEntity> positions
    ) {
        String cardLines = IntStream.range(0, cards.size())
                .mapToObj(i -> {
                    DrawnCard drawn = cards.get(i);
                    TarotCardEntity card = drawn.entity();
                    String orientation = drawn.reversed()
                            ? AgentConstant.ORIENTATION_REVERSED.getValue()
                            : AgentConstant.ORIENTATION_UPRIGHT.getValue();
                    if (i < positions.size()) {
                        TarotSpreadPositionEntity pos = positions.get(i);
                        return String.format(
                                AgentConstant.TAROT_POSITIONED_CARD_LINE_FORMAT.getValue(),
                                i + 1,
                                pos.getPositionName(),
                                pos.getPositionMeaning(),
                                card.getNameZh(),
                                card.getNameEn(),
                                orientation,
                                drawn.keywordsSnapshot()
                        );
                    }
                    return String.format(
                            AgentConstant.TAROT_CARD_LINE_FORMAT.getValue(),
                            i + 1,
                            card.getNameZh(),
                            card.getNameEn(),
                            orientation,
                            drawn.keywordsSnapshot()
                    );
                })
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");

        String basePrompt = AgentConstant.TAROT_USER_PROMPT_TEMPLATE.getValue()
                .formatted(question, spreadLabel, cardLines);
        String knowledgeRef = tarotKnowledgeService.buildCompactDrawnCardsReference(cards, question);
        if (knowledgeRef == null || knowledgeRef.isBlank()) {
            return basePrompt;
        }
        return basePrompt + "\n\n" + RagConstant.PROMPT_RAG_SECTION_HEADER + "\n" + knowledgeRef;
    }

    /**
     * 前置准备一次完整占卜所需的参数校验、牌阵定位、配额抢占、抽牌与精简提示词构建。
     *
     * @param request         占卜请求
     * @param headerSessionId 请求头会话 ID
     * @param headerUserId    请求头用户 ID
     * @param guardUser       当前受防护认证用户
     * @return 准备完成的占卜上下文对象
     */
    private PreparedReading prepareReading(
            TarotReadingRequest request,
            String headerSessionId,
            String headerUserId,
            AuthenticatedUser guardUser
    ) {
        if (request == null || request.question() == null || request.question().isBlank()) {
            throw new IllegalArgumentException(AgentConstant.ERROR_QUESTION_BLANK.getValue());
        }
        String trimmedQuestion = request.question().trim();
        if (trimmedQuestion.length() > AgentConstant.MAX_QUESTION_LENGTH) {
            throw new IllegalArgumentException(
                    AgentConstant.ERROR_QUESTION_TOO_LONG.getValue().formatted(AgentConstant.MAX_QUESTION_LENGTH)
            );
        }
        String sessionId = resolveNewSessionId(request.sessionId(), headerSessionId);
        String agentUserId = resolveAgentUserId(request.userId(), headerUserId, null);
        Long dbUserId = resolveDbUserId(agentUserId);

        String requestedSpread = request.resolvedSpreadType();
        TarotSpreadEntity spread = findEnabledSpread(requestedSpread);
        List<TarotSpreadPositionEntity> positions = spread == null
                ? List.of()
                : spreadPositionMapper.selectList(
                        new LambdaQueryWrapper<TarotSpreadPositionEntity>()
                                .eq(TarotSpreadPositionEntity::getSpreadId, spread.getId())
                                .orderByAsc(TarotSpreadPositionEntity::getPositionIndex)
                );

        int cardCount;
        if (spread != null) {
            // 预设牌阵严格锁定牌阵规定张数，防止恶意传入 cardCount=78 膨胀 Prompt Token
            cardCount = spread.getCardCount();
        } else {
            cardCount = request.resolvedCardCount();
            if (cardCount > AgentConstant.MAX_CUSTOM_CARD_COUNT) {
                throw new IllegalArgumentException(
                        AgentConstant.ERROR_CUSTOM_CARD_COUNT_EXCEEDED.getValue()
                                .formatted(AgentConstant.MAX_CUSTOM_CARD_COUNT)
                );
            }
        }
        DeckScope deckScope = spread != null && spread.getDeckScope() != null
                ? spread.getDeckScope()
                : DeckScope.FULL_78;
        String spreadLabel = spread != null ? spread.getName() : requestedSpread;

        boolean acquiredDailyAiSingle = false;
        if (guardUser != null
                && spread != null
                && AgentConstant.SPREAD_CODE_SINGLE_CARD.equalsIgnoreCase(spread.getCode())) {
            if (!dailySingleDrawService.tryAcquireDailyAiSingleQuota(guardUser.userId())) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        AgentConstant.ERROR_DAILY_AI_SINGLE_ALREADY_DRAWN.getValue()
                );
            }
            acquiredDailyAiSingle = true;
        }

        List<DrawnCard> drawnCards = tarotDeckService.drawCardEntities(cardCount, deckScope);
        String prompt = buildPrompt(trimmedQuestion, spreadLabel, drawnCards, positions);
        RuntimeContext runtimeContext = RuntimeContext.builder()
                .userId(agentUserId)
                .sessionId(sessionId)
                .build();
        List<TarotCard> cards = drawnCards.stream().map(DrawnCard::toCard).toList();
        return new PreparedReading(
                trimmedQuestion,
                sessionId,
                dbUserId,
                spread,
                positions,
                spreadLabel,
                drawnCards,
                cards,
                prompt,
                runtimeContext,
                acquiredDailyAiSingle
        );
    }

    /**
     * 在事务中持久化首轮占卜会话、抽牌明细与问答消息。
     *
     * @param prepared       前置占卜上下文
     * @param interpretation 完整 AI 解读文本
     */
    private void persistReadingResult(PreparedReading prepared, String interpretation) {
        transactionTemplate.executeWithoutResult(status -> {
            TarotSessionEntity session = new TarotSessionEntity();
            session.setSessionId(prepared.sessionId());
            session.setUserId(prepared.dbUserId());
            session.setSpreadId(prepared.spread() != null ? prepared.spread().getId() : null);
            session.setQuestion(prepared.trimmedQuestion());
            session.setSummary(abbreviate(interpretation, AgentConstant.SUMMARY_MAX_LENGTH));
            session.setStatus(SessionStatus.ACTIVE);
            sessionMapper.insert(session);

            for (int i = 0; i < prepared.drawnCards().size(); i++) {
                DrawnCard drawn = prepared.drawnCards().get(i);
                TarotSpreadPositionEntity pos = i < prepared.positions().size() ? prepared.positions().get(i) : null;

                TarotSessionCardEntity sessionCard = new TarotSessionCardEntity();
                sessionCard.setTarotSessionId(session.getId());
                sessionCard.setCardId(drawn.entity().getId());
                sessionCard.setPositionIndex(i + 1);
                sessionCard.setPositionName(
                        pos != null ? pos.getPositionName() : AgentConstant.POSITION_NAME_FORMAT.getValue().formatted(i + 1)
                );
                sessionCard.setPositionMeaning(pos != null ? pos.getPositionMeaning() : null);
                sessionCard.setReversed(drawn.reversed());
                sessionCard.setKeywordsSnapshot(drawn.keywordsSnapshot());
                sessionCardMapper.insert(sessionCard);
            }

            insertMessage(session.getId(), MessageRole.USER, prepared.prompt(), 1);
            insertMessage(session.getId(), MessageRole.ASSISTANT, interpretation, 1);
        });
    }

    /**
     * 在事务中持久化单轮追问用户提问与 AI 回复并返回轮次号。
     *
     * @param session   占卜会话实体
     * @param message   用户追问内容
     * @param replyText AI 回复文本
     * @return 当前追问轮次号
     */
    private int persistChatRound(TarotSessionEntity session, String message, String replyText) {
        Integer roundNo = transactionTemplate.execute(status -> {
            TarotSessionMessageEntity lastMsg = sessionMessageMapper.selectOne(
                    new LambdaQueryWrapper<TarotSessionMessageEntity>()
                            .eq(TarotSessionMessageEntity::getTarotSessionId, session.getId())
                            .orderByDesc(TarotSessionMessageEntity::getRoundNo)
                            .orderByDesc(TarotSessionMessageEntity::getId)
                            .last(AuthConstant.SQL_LIMIT_1)
            );
            int nextRound = lastMsg != null && lastMsg.getRoundNo() != null ? lastMsg.getRoundNo() + 1 : 1;
            insertMessage(session.getId(), MessageRole.USER, message, nextRound);
            insertMessage(session.getId(), MessageRole.ASSISTANT, replyText, nextRound);
            sessionMapper.updateById(session);
            return nextRound;
        });
        return roundNo != null ? roundNo : 1;
    }

    /**
     * 构造返回给 SSE 完成事件的 Token 用量摘要映射。
     *
     * @param usage      大模型返回的真实用量（可为 {@code null}）
     * @param promptText 提示词文本（回退估算用）
     * @param replyText  回复文本（回退估算用）
     * @return 用量统计映射
     */
    private Map<String, Integer> buildUsageSummary(ChatUsage usage, String promptText, String replyText) {
        boolean hasReal = usage != null && (usage.getInputTokens() > 0 || usage.getOutputTokens() > 0);
        int promptTokens = hasReal ? Math.max(usage.getInputTokens(), 0) : aiUsageGuardService.estimateTokens(promptText);
        int completionTokens = hasReal ? Math.max(usage.getOutputTokens(), 0) : aiUsageGuardService.estimateTokens(replyText);
        int cachedTokens = hasReal ? Math.max(usage.getCachedTokens(), 0) : 0;
        return Map.of(
                "promptTokens", promptTokens,
                "completionTokens", completionTokens,
                "cachedTokens", cachedTokens,
                "totalTokens", promptTokens + completionTokens
        );
    }

    /**
     * 向客户端安全发送单条 SSE 事件；若连接已断开则标记关闭并释放上游模型订阅。
     *
     * @param emitter   SSE 发射器
     * @param closed    关闭状态原子标记
     * @param subRef    上游订阅引用
     * @param eventName SSE 事件名
     * @param payload   事件载荷对象
     */
    private void sendSseEvent(
            SseEmitter emitter,
            AtomicBoolean closed,
            AtomicReference<Disposable> subRef,
            String eventName,
            Object payload
    ) {
        if (closed.get()) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().name(eventName).data(payload));
        } catch (Exception ex) {
            closed.set(true);
            disposeQuietly(subRef.get());
        }
    }

    /**
     * 容错完成 SSE 发射器。
     *
     * @param emitter SSE 发射器
     */
    private void safeCompleteEmitter(SseEmitter emitter) {
        try {
            emitter.complete();
        } catch (Exception ignored) {
        }
    }

    /**
     * 安全释放 Reactor 订阅。
     *
     * @param disposable 订阅句柄
     */
    private void disposeQuietly(Disposable disposable) {
        if (disposable != null && !disposable.isDisposed()) {
            disposable.dispose();
        }
    }

    /**
     * 占卜前置准备上下文内部记录。
     */
    private record PreparedReading(
            String trimmedQuestion,
            String sessionId,
            Long dbUserId,
            TarotSpreadEntity spread,
            List<TarotSpreadPositionEntity> positions,
            String spreadLabel,
            List<DrawnCard> drawnCards,
            List<TarotCard> cards,
            String prompt,
            RuntimeContext runtimeContext,
            boolean acquiredDailyAiSingle
    ) {
    }

    /**
     * 安全提取大模型返回消息中的纯文本内容。
     *
     * @param reply 模型响应消息
     * @return 文本内容
     */
    private String extractText(Msg reply) {
        return reply != null && reply.getTextContent() != null ? reply.getTextContent() : "";
    }

    /**
     * 按最大字符数截断摘要文本并追加省略号。
     *
     * @param text   原始文本
     * @param maxLen 最大长度
     * @return 截断后的摘要文本
     */
    private String abbreviate(String text, int maxLen) {
        if (text == null || text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen) + AgentConstant.ELLIPSIS;
    }

    /**
     * 从两个候选字符串中返回第一个非空白值。
     *
     * @param first  首选值
     * @param second 备选值
     * @return 第一个非空白字符串，均为空时返回 {@code null}
     */
    private String firstNonBlank(String first, String second) {
        String a = trimToNull(first);
        return a != null ? a : trimToNull(second);
    }

    /**
     * 去除字符串首尾空白，若为空白则返回 {@code null}。
     *
     * @param value 原始字符串
     * @return 去空白字符串或 {@code null}
     */
    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
