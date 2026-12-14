package com.gyp.tarot.model;

/**
 * 塔罗牌阵单个牌位展示模型。
 *
 * @param positionIndex   牌位序号（从 1 开始）
 * @param positionName    牌位名称（如：过去、现在、未来）
 * @param positionMeaning 牌位含义说明
 */
public record TarotSpreadPositionView(
        int positionIndex,
        String positionName,
        String positionMeaning
) {
}
