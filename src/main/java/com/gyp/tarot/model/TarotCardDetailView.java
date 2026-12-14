package com.gyp.tarot.model;

import com.gyp.tarot.enums.ArcanaType;
import com.gyp.tarot.enums.TarotElement;
import com.gyp.tarot.enums.TarotSuit;

/**
 * 塔罗牌完整元数据展示模型，供牌库浏览与前端图鉴展示使用。
 *
 * @param number           全套牌库唯一编号（0-77）
 * @param code             塔罗牌唯一编码
 * @param arcanaType       阿卡纳类型（MAJOR / MINOR）
 * @param suit             花色（NONE / WANDS / CUPS / SWORDS / PENTACLES）
 * @param suitRank         所属系列内序号（大阿卡纳 0-21，小阿卡纳 1-14）
 * @param name             牌面中文名称
 * @param englishName      牌面英文名称
 * @param element          四元素属性
 * @param uprightKeywords  正位关键词
 * @param reversedKeywords 逆位关键词
 * @param imageUrl         卡面图片路径
 * @param ragDocKey        关联 RAG 文档库的唯一索引键
 */
public record TarotCardDetailView(
        int number,
        String code,
        ArcanaType arcanaType,
        TarotSuit suit,
        int suitRank,
        String name,
        String englishName,
        TarotElement element,
        String uprightKeywords,
        String reversedKeywords,
        String imageUrl,
        String ragDocKey
) {
}
