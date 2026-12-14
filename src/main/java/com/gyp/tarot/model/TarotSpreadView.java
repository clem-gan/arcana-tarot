package com.gyp.tarot.model;

import com.gyp.tarot.enums.DeckScope;
import com.gyp.tarot.enums.SpreadCategory;

import java.util.List;

/**
 * 塔罗牌阵详情展示模型，包含牌阵基础信息及按顺序排列的牌位定义。
 *
 * @param code        牌阵唯一编码
 * @param name        牌阵名称
 * @param description 牌阵适用场景描述
 * @param category    牌阵主题分类
 * @param cardCount   需要抽取的塔罗牌张数
 * @param deckScope   使用的牌库范围（仅大阿卡纳或全套 78 张）
 * @param positions   有序牌位列表
 */
public record TarotSpreadView(
        String code,
        String name,
        String description,
        SpreadCategory category,
        int cardCount,
        DeckScope deckScope,
        List<TarotSpreadPositionView> positions
) {
}
