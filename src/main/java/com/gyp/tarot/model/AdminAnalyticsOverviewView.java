package com.gyp.tarot.model;

import java.util.List;

/**
 * 类 Halo 管理后台仪表盘统计总览视图。
 *
 * @param totalPv        历史累计页面访问量（PV）
 * @param totalUv        历史累计独立访客数（UV）
 * @param todayPv        今日访问量（PV）
 * @param todayUv        今日独立访客数（UV）
 * @param totalUsers     注册用户总数
 * @param totalSessions  占卜会话总数
 * @param totalMessages  对话消息总数
 * @param todayAiCalls   今日成功放行的 AI 调用次数
 * @param todayAiTokens  今日累计 AI Token 消耗量
 * @param blockedAiCalls 累计拦截的异常 AI 请求次数
 * @param dailyTrends    近 N 天每日 PV/UV/占卜/Token 趋势序列
 * @param topPaths       热门访问路径排行榜
 * @param spreadStats    各牌阵使用次数分布
 */
public record AdminAnalyticsOverviewView(
        long totalPv,
        long totalUv,
        long todayPv,
        long todayUv,
        long totalUsers,
        long totalSessions,
        long totalMessages,
        long todayAiCalls,
        long todayAiTokens,
        long blockedAiCalls,
        List<DailyTrendPoint> dailyTrends,
        List<PathCountView> topPaths,
        List<SpreadUsageView> spreadStats
) {
}
