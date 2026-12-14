package com.gyp.tarot.model;

import com.gyp.tarot.enums.AgentConstant;

/**
 * 塔罗占卜请求参数模型。
 *
 * @param question   提问者的占卜问题（必填，不可为空白）
 * @param spreadType 牌阵编码或名称（可选，未传时默认使用 {@link AgentConstant#DEFAULT_SPREAD_TYPE}）
 * @param cardCount  抽取牌数（可选，若命中预设牌阵则默认取牌阵张数，否则默认 {@link AgentConstant#DEFAULT_CARD_COUNT}，范围 1-78）
 * @param sessionId  可选的外部指定会话标识（未传时自动生成 UUID）
 * @param userId     可选的用户标识（未传时默认视为访客）
 */
public record TarotReadingRequest(
        String question,     // 提问者的占卜问题
        String spreadType,   // 牌阵编码（如 three_card_time）
        Integer cardCount,   // 抽取的塔罗牌数量（1-78）
        String sessionId,    // 可选的占卜会话 ID
        String userId        // 可选的用户 ID
) {

    /**
     * 兼容仅传入问题、牌阵与牌数的三参构造器。
     *
     * @param question   占卜问题
     * @param spreadType 牌阵类型
     * @param cardCount  抽牌数量
     */
    public TarotReadingRequest(String question, String spreadType, Integer cardCount) {
        this(question, spreadType, cardCount, null, null);
    }

    /**
     * 解析实际使用的牌阵类型；若未指定或为空白则返回默认值。
     *
     * @return 去除首尾空白后的牌阵名称
     */
    public String resolvedSpreadType() {
        return (spreadType == null || spreadType.isBlank())
                ? AgentConstant.DEFAULT_SPREAD_TYPE.getValue()
                : spreadType.trim();
    }

    /**
     * 解析并校验实际抽取的牌数；若未指定则返回默认值 {@link AgentConstant#DEFAULT_CARD_COUNT}。
     *
     * @return 合法的抽牌数量（1 到 78 之间）
     * @throws IllegalArgumentException 当 {@code cardCount} 小于 1 或大于 78 时抛出
     */
    public int resolvedCardCount() {
        return resolvedCardCount(AgentConstant.DEFAULT_CARD_COUNT);
    }

    /**
     * 解析并校验实际抽取的牌数；若未指定则回退到指定的默认张数。
     *
     * @param defaultCount 未传 {@code cardCount} 时的默认张数
     * @return 合法的抽牌数量（1 到 78 之间）
     * @throws IllegalArgumentException 当抽牌数量小于 1 或大于 78 时抛出
     */
    public int resolvedCardCount(int defaultCount) {
        int count = cardCount == null ? defaultCount : cardCount;
        if (count < AgentConstant.MIN_CARD_COUNT || count > AgentConstant.MAX_CARD_COUNT) {
            throw new IllegalArgumentException(
                    AgentConstant.ERROR_CARD_COUNT_OUT_OF_RANGE.getValue()
                            .formatted(AgentConstant.MIN_CARD_COUNT, AgentConstant.MAX_CARD_COUNT)
            );
        }
        return count;
    }
}
