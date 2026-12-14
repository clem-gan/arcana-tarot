package com.gyp.tarot.model;

/**
 * 每日单牌今日抽取状态响应视图。
 *
 * @param drawnToday 今日是否已抽取单牌
 * @param date       统计日期（ISO 日期，如 {@code 2026-12-14}）
 * @param card       今日已抽取的塔罗牌详情（未抽取时为 {@code null}）
 */
public record DailySingleDrawStatusView(
        boolean drawnToday,
        String date,
        TarotCard card
) {
}
