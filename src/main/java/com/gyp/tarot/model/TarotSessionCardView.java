package com.gyp.tarot.model;

/**
 * 会话详情中单张抽牌结果与牌位展示模型。
 *
 * @param positionIndex   牌位序号（从 1 开始）
 * @param positionName    牌位名称
 * @param positionMeaning 牌位含义
 * @param cardNumber      塔罗牌编号（0-77）
 * @param cardCode        塔罗牌唯一编码
 * @param cardName        牌面中文名
 * @param cardEnglishName 牌面英文名
 * @param reversed        是否逆位
 * @param keywords        抽牌当次对应的正/逆位关键词快照
 */
public record TarotSessionCardView(
        int positionIndex,
        String positionName,
        String positionMeaning,
        int cardNumber,
        String cardCode,
        String cardName,
        String cardEnglishName,
        boolean reversed,
        String keywords
) {
}
