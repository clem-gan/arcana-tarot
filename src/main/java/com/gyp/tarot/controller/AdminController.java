package com.gyp.tarot.controller;

import com.gyp.tarot.config.TarotAiGuardProperties;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.enums.BlacklistTargetType;
import com.gyp.tarot.enums.CrawlerAction;
import com.gyp.tarot.enums.UserRole;
import com.gyp.tarot.enums.UserStatus;
import com.gyp.tarot.model.AdminAnalyticsOverviewView;
import com.gyp.tarot.model.AiUsageLogView;
import com.gyp.tarot.model.BlacklistCreateRequest;
import com.gyp.tarot.model.CrawlerDetectionLogView;
import com.gyp.tarot.model.PageResponse;
import com.gyp.tarot.model.SecurityBlacklistView;
import com.gyp.tarot.model.SecuritySummaryView;
import com.gyp.tarot.model.SiteAccessLogView;
import com.gyp.tarot.model.TarotKnowledgeStatsView;
import com.gyp.tarot.model.TarotSessionDetailView;
import com.gyp.tarot.model.TarotSessionSummaryView;
import com.gyp.tarot.model.UpdateUserRoleRequest;
import com.gyp.tarot.model.UpdateUserStatusRequest;
import com.gyp.tarot.model.UserProfileView;
import com.gyp.tarot.security.AuthenticatedUser;
import com.gyp.tarot.service.AdminAnalyticsService;
import com.gyp.tarot.service.AdminService;
import com.gyp.tarot.service.AntiCrawlerService;
import com.gyp.tarot.service.TarotKnowledgeService;
import com.gyp.tarot.service.TarotReadingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理员后台接口控制器（仅 {@code ROLE_ADMIN} 可访问）。
 */
@RestController
@RequestMapping(ApiPathConstant.API_ADMIN_BASE)
@PreAuthorize(AuthConstant.PREAUTH_HAS_ROLE_ADMIN)
public class AdminController {

    /**
     * 管理员用户与全站会话管理服务。
     */
    private final AdminService adminService;

    /**
     * 管理员访问审计与 AI 用量统计服务。
     */
    private final AdminAnalyticsService adminAnalyticsService;

    /**
     * 塔罗牌义 RAG 知识库服务。
     */
    private final TarotKnowledgeService tarotKnowledgeService;

    /**
     * 塔罗 AI 占卜解读业务服务。
     */
    private final TarotReadingService tarotReadingService;

    /**
     * 反爬虫与 IP/设备黑名单管理服务。
     */
    private final AntiCrawlerService antiCrawlerService;

    /**
     * AI 防护与可信代理头配置属性。
     */
    private final TarotAiGuardProperties aiGuardProperties;

    /**
     * 构造管理员后台接口控制器。
     *
     * @param adminService          管理员用户与全站会话管理服务
     * @param adminAnalyticsService 管理员访问审计与 AI 用量统计服务
     * @param tarotKnowledgeService 塔罗牌义 RAG 知识库服务
     * @param tarotReadingService   塔罗 AI 占卜解读业务服务
     * @param antiCrawlerService    反爬虫与 IP/设备黑名单管理服务
     * @param aiGuardProperties     AI 防护与可信代理头配置属性
     */
    public AdminController(
            AdminService adminService,
            AdminAnalyticsService adminAnalyticsService,
            TarotKnowledgeService tarotKnowledgeService,
            TarotReadingService tarotReadingService,
            AntiCrawlerService antiCrawlerService,
            TarotAiGuardProperties aiGuardProperties
    ) {
        this.adminService = adminService;
        this.adminAnalyticsService = adminAnalyticsService;
        this.tarotKnowledgeService = tarotKnowledgeService;
        this.tarotReadingService = tarotReadingService;
        this.antiCrawlerService = antiCrawlerService;
        this.aiGuardProperties = aiGuardProperties;
    }

    /**
     * 分页查询全站用户列表。
     *
     * @param page    页码（从 1 开始）
     * @param size    每页条数
     * @param keyword 用户名/邮箱/昵称关键字
     * @param role    用户角色筛选
     * @param status  用户状态筛选
     * @return 用户分页结果
     */
    @GetMapping(ApiPathConstant.ADMIN_USERS)
    public PageResponse<UserProfileView> listUsers(
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_PARAM) long page,
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_SIZE_PARAM) long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) UserStatus status
    ) {
        return adminService.listUsers(page, size, keyword, role, status);
    }

    /**
     * 启用或禁用指定用户（禁用时立即踢下线）。
     *
     * @param operator 当前操作管理员
     * @param userId   目标用户 ID
     * @param request  目标状态更新请求
     * @return 更新后的用户资料视图
     */
    @PatchMapping(ApiPathConstant.ADMIN_USER_STATUS)
    public UserProfileView updateUserStatus(
            @AuthenticationPrincipal AuthenticatedUser operator,
            @PathVariable Long userId,
            @RequestBody UpdateUserStatusRequest request
    ) {
        return adminService.updateUserStatus(
                operator.userId(),
                userId,
                request != null ? request.status() : null
        );
    }

    /**
     * 修改指定用户的角色（USER / ADMIN）。
     *
     * @param operator 当前操作管理员
     * @param userId   目标用户 ID
     * @param request  目标角色更新请求
     * @return 更新后的用户资料视图
     */
    @PatchMapping(ApiPathConstant.ADMIN_USER_ROLE)
    public UserProfileView updateUserRole(
            @AuthenticationPrincipal AuthenticatedUser operator,
            @PathVariable Long userId,
            @RequestBody UpdateUserRoleRequest request
    ) {
        return adminService.updateUserRole(
                operator.userId(),
                userId,
                request != null ? request.role() : null
        );
    }

    /**
     * 分页查看全平台占卜会话记录（支持按 userId 与关键字搜索）。
     *
     * @param page    页码（从 1 开始）
     * @param size    每页条数
     * @param userId  归属用户 ID 筛选
     * @param keyword 问题/会话/牌阵关键字
     * @return 占卜会话分页结果
     */
    @GetMapping(ApiPathConstant.ADMIN_SESSIONS)
    public PageResponse<TarotSessionSummaryView> listAllSessions(
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_PARAM) long page,
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_SIZE_PARAM) long size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String keyword
    ) {
        return adminService.listAllSessions(page, size, userId, keyword);
    }

    /**
     * 查看任意占卜会话的抽牌明细及全部提问/AI回答轮次。
     *
     * @param operator  当前操作管理员
     * @param sessionId 占卜会话 ID
     * @return 占卜会话完整详情
     */
    @GetMapping(ApiPathConstant.ADMIN_SESSION_BY_ID)
    public TarotSessionDetailView sessionDetail(
            @AuthenticationPrincipal AuthenticatedUser operator,
            @PathVariable String sessionId
    ) {
        return tarotReadingService.getSessionDetail(sessionId, operator);
    }

    /**
     * 管理员清理删除指定占卜会话记录。
     *
     * @param operator  当前操作管理员
     * @param sessionId 占卜会话 ID
     * @return 会话删除确认映射
     */
    @DeleteMapping(ApiPathConstant.ADMIN_SESSION_BY_ID)
    public Map<String, Object> deleteSession(
            @AuthenticationPrincipal AuthenticatedUser operator,
            @PathVariable String sessionId
    ) {
        tarotReadingService.clearSession(sessionId, operator);
        return Map.of(
                ApiPathConstant.KEY_SESSION_ID, sessionId,
                ApiPathConstant.KEY_DELETED, true
        );
    }

    /**
     * 获取类 Halo 后台仪表盘统计总览与近 N 天 PV/UV/占卜/Token 趋势。
     *
     * @param days 统计天数
     * @return 后台分析总览数据
     */
    @GetMapping(ApiPathConstant.ADMIN_ANALYTICS_OVERVIEW)
    public AdminAnalyticsOverviewView analyticsOverview(
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_ANALYTICS_DAYS_PARAM) int days
    ) {
        return adminAnalyticsService.getOverview(days);
    }

    /**
     * 分页查看网站访问明细流水。
     *
     * @param page 页码（从 1 开始）
     * @param size 每页条数
     * @param path 可选请求路径模糊过滤
     * @return 访问日志分页结果
     */
    @GetMapping(ApiPathConstant.ADMIN_ANALYTICS_LOGS)
    public PageResponse<SiteAccessLogView> analyticsLogs(
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_PARAM) long page,
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_SIZE_PARAM) long size,
            @RequestParam(required = false) String path
    ) {
        return adminAnalyticsService.listAccessLogs(page, size, path);
    }

    /**
     * 分页查看 AI 接口调用与 Token 消耗/拦截明细日志。
     *
     * @param page        页码（从 1 开始）
     * @param size        每页条数
     * @param blockedOnly 是否仅筛选被限流或凭证拦截的记录
     * @return AI 用量日志分页结果
     */
    @GetMapping(ApiPathConstant.ADMIN_ANALYTICS_AI_USAGE)
    public PageResponse<AiUsageLogView> aiUsageLogs(
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_PARAM) long page,
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_SIZE_PARAM) long size,
            @RequestParam(required = false) Boolean blockedOnly
    ) {
        return adminAnalyticsService.listAiUsageLogs(page, size, blockedOnly);
    }

    /**
     * 查看当前塔罗 RAG 知识库文档数、分片数、向量模型及存储后端统计。
     *
     * @return RAG 知识库统计视图
     */
    @GetMapping(ApiPathConstant.ADMIN_KNOWLEDGE_STATS)
    public TarotKnowledgeStatsView knowledgeStats() {
        return tarotKnowledgeService.getStats();
    }

    /**
     * 重新扫描并重建塔罗 RAG 知识库向量索引。
     *
     * @return 重建后的 RAG 知识库统计视图
     */
    @PostMapping(ApiPathConstant.ADMIN_KNOWLEDGE_REINDEX)
    public TarotKnowledgeStatsView reindexKnowledge() {
        return tarotKnowledgeService.reindex();
    }

    /**
     * 获取反爬虫与黑名单防御统计摘要。
     *
     * @return 安全统计摘要视图
     */
    @GetMapping(ApiPathConstant.ADMIN_SECURITY_SUMMARY)
    public SecuritySummaryView securitySummary() {
        return antiCrawlerService.getSecuritySummary();
    }

    /**
     * 分页查询已加入黑名单的 IP 与设备列表。
     *
     * @param page       页码（从 1 开始）
     * @param size       每页条数
     * @param targetType 目标类型筛选（IP / DEVICE）
     * @param activeOnly 是否仅显示当前生效记录
     * @param keyword    目标值或原因关键字
     * @return 黑名单分页视图
     */
    @GetMapping(ApiPathConstant.ADMIN_SECURITY_BLACKLIST)
    public PageResponse<SecurityBlacklistView> listBlacklist(
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_PARAM) long page,
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_SIZE_PARAM) long size,
            @RequestParam(required = false) BlacklistTargetType targetType,
            @RequestParam(required = false) Boolean activeOnly,
            @RequestParam(required = false) String keyword
    ) {
        return antiCrawlerService.listBlacklist(page, size, targetType, activeOnly, keyword);
    }

    /**
     * 管理员手动将指定 IP 或设备标识加入黑名单（禁止拉黑管理员自己当前 IP 或设备）。
     *
     * @param operator       当前操作管理员
     * @param request        新增黑名单参数
     * @param servletRequest HTTP 请求对象
     * @return 生效后的黑名单视图
     */
    @PostMapping(ApiPathConstant.ADMIN_SECURITY_BLACKLIST)
    public SecurityBlacklistView addBlacklist(
            @AuthenticationPrincipal AuthenticatedUser operator,
            @RequestBody BlacklistCreateRequest request,
            HttpServletRequest servletRequest
    ) {
        String operatorIp = OracleController.extractClientIp(servletRequest, aiGuardProperties.isTrustProxyHeaders());
        return antiCrawlerService.addToBlacklist(
                request,
                operator.userId(),
                operatorIp,
                antiCrawlerService.resolveDeviceCandidates(servletRequest, operatorIp)
        );
    }

    /**
     * 管理员移除或解除指定黑名单记录。
     *
     * @param id 黑名单记录主键 ID
     * @return 移除确认映射
     */
    @DeleteMapping(ApiPathConstant.ADMIN_SECURITY_BLACKLIST_BY_ID)
    public Map<String, Object> removeBlacklist(@PathVariable Long id) {
        antiCrawlerService.removeFromBlacklist(id);
        return Map.of(
                ApiPathConstant.KEY_ID, id,
                ApiPathConstant.KEY_REMOVED, true
        );
    }

    /**
     * 分页查询反爬虫触发拦截与自动封禁审计日志。
     *
     * @param page    页码（从 1 开始）
     * @param size    每页条数
     * @param keyword IP / 设备 / 路径 / 原因关键字
     * @param action  处置动作筛选
     * @return 爬虫审计日志分页视图
     */
    @GetMapping(ApiPathConstant.ADMIN_SECURITY_CRAWLERS)
    public PageResponse<CrawlerDetectionLogView> listCrawlerLogs(
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_PARAM) long page,
            @RequestParam(defaultValue = ApiPathConstant.DEFAULT_PAGE_SIZE_PARAM) long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) CrawlerAction action
    ) {
        return antiCrawlerService.listCrawlerLogs(page, size, keyword, action);
    }
}
