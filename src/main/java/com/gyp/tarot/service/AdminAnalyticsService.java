package com.gyp.tarot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gyp.tarot.entity.AiUsageLogEntity;
import com.gyp.tarot.entity.SiteAccessLogEntity;
import com.gyp.tarot.entity.TarotSessionEntity;
import com.gyp.tarot.entity.TarotSpreadEntity;
import com.gyp.tarot.entity.UserEntity;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.mapper.AiUsageLogMapper;
import com.gyp.tarot.mapper.SiteAccessLogMapper;
import com.gyp.tarot.mapper.TarotSessionMapper;
import com.gyp.tarot.mapper.TarotSessionMessageMapper;
import com.gyp.tarot.mapper.TarotSpreadMapper;
import com.gyp.tarot.mapper.UserMapper;
import com.gyp.tarot.model.AdminAnalyticsOverviewView;
import com.gyp.tarot.model.AiUsageLogView;
import com.gyp.tarot.model.DailyTrendPoint;
import com.gyp.tarot.model.PageResponse;
import com.gyp.tarot.model.PathCountView;
import com.gyp.tarot.model.SiteAccessLogView;
import com.gyp.tarot.model.SpreadUsageView;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 类 Halo 后台管理控制台数据分析服务，负责聚合网站 PV/UV 趋势、热门路径、牌阵分布与 AI 防护日志。
 */
@Service
public class AdminAnalyticsService {

    /**
     * 网站访问日志 Mapper。
     */
    private final SiteAccessLogMapper accessLogMapper;

    /**
     * AI 调用与防护日志 Mapper。
     */
    private final AiUsageLogMapper aiUsageLogMapper;

    /**
     * 用户表 Mapper。
     */
    private final UserMapper userMapper;

    /**
     * 占卜会话主表 Mapper。
     */
    private final TarotSessionMapper sessionMapper;

    /**
     * 会话消息表 Mapper。
     */
    private final TarotSessionMessageMapper sessionMessageMapper;

    /**
     * 牌阵定义表 Mapper。
     */
    private final TarotSpreadMapper spreadMapper;

    /**
     * 构造后台数据分析服务。
     *
     * @param accessLogMapper      访问日志 Mapper
     * @param aiUsageLogMapper     AI 调用日志 Mapper
     * @param userMapper           用户 Mapper
     * @param sessionMapper        占卜会话 Mapper
     * @param sessionMessageMapper 会话消息 Mapper
     * @param spreadMapper         牌阵 Mapper
     */
    public AdminAnalyticsService(
            SiteAccessLogMapper accessLogMapper,
            AiUsageLogMapper aiUsageLogMapper,
            UserMapper userMapper,
            TarotSessionMapper sessionMapper,
            TarotSessionMessageMapper sessionMessageMapper,
            TarotSpreadMapper spreadMapper
    ) {
        this.accessLogMapper = accessLogMapper;
        this.aiUsageLogMapper = aiUsageLogMapper;
        this.userMapper = userMapper;
        this.sessionMapper = sessionMapper;
        this.sessionMessageMapper = sessionMessageMapper;
        this.spreadMapper = spreadMapper;
    }

    /**
     * 获取控制台总览指标与近 N 天访问/占卜/Token 趋势数据（通过数据库侧 SQL 聚合避免全表内存加载）。
     *
     * @param days 统计天数（限制在 1~30 天之间）
     * @return 管理员控制台统计总览视图
     */
    public AdminAnalyticsOverviewView getOverview(int days) {
        int safeDays = Math.min(Math.max(days, ApiPathConstant.MIN_ANALYTICS_DAYS), ApiPathConstant.MAX_ANALYTICS_DAYS);
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(safeDays - 1L);
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime todayStart = today.atStartOfDay();

        long totalPv = countSafe(accessLogMapper.selectCount(null));
        long totalUv = accessLogMapper.countDistinctVisitors();
        long todayPv = accessLogMapper.countPvSince(todayStart);
        long todayUv = accessLogMapper.countDistinctVisitorsSince(todayStart);

        Map<LocalDate, Long> pvByDay = new HashMap<>();
        Map<LocalDate, Long> uvByDay = new HashMap<>();
        for (Map<String, Object> row : accessLogMapper.selectDailyAccessStats(startDateTime)) {
            LocalDate day = asLocalDate(rowValue(row, "stat_date"));
            if (day != null) {
                pvByDay.put(day, asLong(rowValue(row, "pv")));
                uvByDay.put(day, asLong(rowValue(row, "uv")));
            }
        }

        Map<LocalDate, Long> readingsByDay = new HashMap<>();
        for (Map<String, Object> row : sessionMapper.selectDailyReadings(startDateTime)) {
            LocalDate day = asLocalDate(rowValue(row, "stat_date"));
            if (day != null) {
                readingsByDay.put(day, asLong(rowValue(row, "cnt")));
            }
        }

        long todayAiCalls = aiUsageLogMapper.countAllowedCallsSince(todayStart);
        long todayAiTokens = aiUsageLogMapper.sumAllowedTokensSince(todayStart);
        long blockedAiCalls = aiUsageLogMapper.countBlockedCalls();
        Map<LocalDate, Long> tokensByDay = new HashMap<>();
        for (Map<String, Object> row : aiUsageLogMapper.selectDailyAllowedTokens(startDateTime)) {
            LocalDate day = asLocalDate(rowValue(row, "stat_date"));
            if (day != null) {
                tokensByDay.put(day, asLong(rowValue(row, "tokens")));
            }
        }

        List<DailyTrendPoint> dailyTrends = new ArrayList<>(safeDays);
        for (int i = 0; i < safeDays; i++) {
            LocalDate day = startDate.plusDays(i);
            dailyTrends.add(new DailyTrendPoint(
                    day.toString(),
                    pvByDay.getOrDefault(day, 0L),
                    uvByDay.getOrDefault(day, 0L),
                    readingsByDay.getOrDefault(day, 0L),
                    tokensByDay.getOrDefault(day, 0L)
            ));
        }

        List<PathCountView> topPaths = accessLogMapper.selectTopPaths(ApiPathConstant.TOP_PATHS_LIMIT).stream()
                .map(row -> new PathCountView(String.valueOf(rowValue(row, "path")), asLong(rowValue(row, "cnt"))))
                .toList();

        Map<Long, TarotSpreadEntity> spreadMap = spreadMapper.selectList(null).stream()
                .collect(Collectors.toMap(TarotSpreadEntity::getId, s -> s));
        List<SpreadUsageView> spreadStats = sessionMapper.selectSpreadUsageStats().stream()
                .map(row -> {
                    long spreadId = asLong(rowValue(row, "spread_id"));
                    long count = asLong(rowValue(row, "cnt"));
                    if (spreadId < 0) {
                        return new SpreadUsageView(
                                AiGuardConstant.CODE_CUSTOM_SPREAD,
                                AiGuardConstant.LABEL_CUSTOM_SPREAD,
                                count
                        );
                    }
                    TarotSpreadEntity sp = spreadMap.get(spreadId);
                    return new SpreadUsageView(
                            sp != null ? sp.getCode() : String.valueOf(spreadId),
                            sp != null ? sp.getName() : AiGuardConstant.LABEL_UNKNOWN_SPREAD,
                            count
                    );
                })
                .toList();

        long totalUsers = countSafe(userMapper.selectCount(null));
        long totalSessions = countSafe(sessionMapper.selectCount(null));
        long totalMessages = countSafe(sessionMessageMapper.selectCount(null));

        return new AdminAnalyticsOverviewView(
                totalPv,
                totalUv,
                todayPv,
                todayUv,
                totalUsers,
                totalSessions,
                totalMessages,
                todayAiCalls,
                todayAiTokens,
                blockedAiCalls,
                dailyTrends,
                topPaths,
                spreadStats
        );
    }

    /**
     * 分页查询网站访问流水日志，支持按路径关键字过滤。
     *
     * @param page        页码
     * @param size        每页条数
     * @param pathKeyword 路径关键字筛选
     * @return 访问流水分页视图
     */
    public PageResponse<SiteAccessLogView> listAccessLogs(long page, long size, String pathKeyword) {
        long safePage = Math.max(page, ApiPathConstant.MIN_PAGE);
        long safeSize = Math.min(Math.max(size, ApiPathConstant.MIN_PAGE_SIZE), ApiPathConstant.MAX_PAGE_SIZE);
        String kw = pathKeyword == null || pathKeyword.isBlank() ? null : pathKeyword.trim();

        Page<SiteAccessLogEntity> result = accessLogMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<SiteAccessLogEntity>()
                        .like(kw != null, SiteAccessLogEntity::getPath, kw)
                        .orderByDesc(SiteAccessLogEntity::getId)
        );
        List<SiteAccessLogEntity> records = result.getRecords();
        Set<Long> userIds = records.stream()
                .map(SiteAccessLogEntity::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> usernames = userIds.isEmpty()
                ? Map.of()
                : userMapper.selectByIds(userIds).stream()
                        .collect(Collectors.toMap(UserEntity::getId, UserEntity::getUsername));

        List<SiteAccessLogView> views = records.stream()
                .map(log -> new SiteAccessLogView(
                        log.getId(),
                        log.getVisitorId(),
                        log.getIpAddress(),
                        log.getUserId(),
                        log.getUserId() != null
                                ? usernames.getOrDefault(log.getUserId(), String.valueOf(log.getUserId()))
                                : AiGuardConstant.LABEL_VISITOR,
                        log.getMethod(),
                        log.getPath(),
                        log.getStatusCode() != null ? log.getStatusCode() : 0,
                        log.getUserAgent(),
                        log.getReferer(),
                        log.getDurationMs() != null ? log.getDurationMs() : 0L,
                        log.getCreatedAt()
                ))
                .toList();
        return new PageResponse<>(result.getCurrent(), result.getSize(), result.getTotal(), views);
    }

    /**
     * 分页查询 AI 接口调用与限流/Token 监控日志。
     *
     * @param page        页码
     * @param size        每页条数
     * @param blockedOnly 是否仅显示被拦截请求
     * @return AI 使用记录分页视图
     */
    public PageResponse<AiUsageLogView> listAiUsageLogs(long page, long size, Boolean blockedOnly) {
        long safePage = Math.max(page, ApiPathConstant.MIN_PAGE);
        long safeSize = Math.min(Math.max(size, ApiPathConstant.MIN_PAGE_SIZE), ApiPathConstant.MAX_PAGE_SIZE);

        Page<AiUsageLogEntity> result = aiUsageLogMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<AiUsageLogEntity>()
                        .eq(Boolean.TRUE.equals(blockedOnly), AiUsageLogEntity::getBlocked, true)
                        .orderByDesc(AiUsageLogEntity::getId)
        );
        List<AiUsageLogView> views = result.getRecords().stream()
                .map(item -> new AiUsageLogView(
                        item.getId(),
                        item.getUserId(),
                        item.getUsername(),
                        item.getIpAddress(),
                        item.getEndpoint(),
                        item.getPromptTokens() != null ? item.getPromptTokens() : 0,
                        item.getCompletionTokens() != null ? item.getCompletionTokens() : 0,
                        item.getTotalTokens() != null ? item.getTotalTokens() : 0,
                        item.getDurationMs() != null ? item.getDurationMs() : 0L,
                        Boolean.TRUE.equals(item.getBlocked()),
                        item.getBlockReason(),
                        item.getCreatedAt()
                ))
                .toList();
        return new PageResponse<>(result.getCurrent(), result.getSize(), result.getTotal(), views);
    }

    /**
     * 将可能为 {@code null} 的计数查询结果安全转换为长整型。
     *
     * @param value 数据库计数值
     * @return 非负计数
     */
    private long countSafe(Long value) {
        return value != null ? value : 0L;
    }

    /**
     * 大小写兼容地从聚合行映射中读取指定列值。
     *
     * @param row    聚合查询行映射
     * @param column 目标列名
     * @return 对应列值，未命中时返回 {@code null}
     */
    private Object rowValue(Map<String, Object> row, String column) {
        if (row == null) {
            return null;
        }
        if (row.containsKey(column)) {
            return row.get(column);
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(column)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * 将数据库返回的日期对象转换为 {@link LocalDate}。
     *
     * @param value 日期字段值
     * @return 解析后的日期对象
     */
    private LocalDate asLocalDate(Object value) {
        if (value instanceof LocalDate ld) {
            return ld;
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (value != null) {
            return LocalDate.parse(value.toString().substring(0, 10));
        }
        return null;
    }

    /**
     * 将数据库数值列安全转换为 {@code long}。
     *
     * @param value 数值对象
     * @return 长整型数值，空值返回 0
     */
    private long asLong(Object value) {
        if (value instanceof Number num) {
            return num.longValue();
        }
        if (value != null) {
            return Long.parseLong(value.toString());
        }
        return 0L;
    }
}
