package com.gyp.tarot.model;

/**
 * 按天聚合的访问与占卜趋势数据点。
 *
 * @param date     日期（yyyy-MM-dd）
 * @param pv       当日访问量（PV）
 * @param uv       当日独立访客数（UV）
 * @param readings 当日占卜次数
 * @param tokens   当日 AI Token 消耗量
 */
public record DailyTrendPoint(
        String date,
        long pv,
        long uv,
        long readings,
        long tokens
) {
}
