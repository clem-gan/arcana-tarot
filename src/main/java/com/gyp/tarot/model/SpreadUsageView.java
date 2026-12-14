package com.gyp.tarot.model;

/**
 * 塔罗牌阵使用频率统计视图。
 *
 * @param spreadCode 牌阵编码
 * @param spreadName 牌阵名称
 * @param count      累计使用次数
 */
public record SpreadUsageView(
        String spreadCode,
        String spreadName,
        long count
) {
}
