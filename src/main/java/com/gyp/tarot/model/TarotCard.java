package com.gyp.tarot.model;

/**
 * 塔罗牌实例数据模型，表示一次抽牌结果中的单张牌及其正逆位状态。
 *
 * @param number      塔罗牌编号（0-77）
 * @param name        牌面中文名称
 * @param englishName 牌面英文名称
 * @param reversed    是否为逆位（true 表示逆位，false 表示正位）
 * @param keywords    当前正/逆位对应的核心关键词
 * @param code        牌面唯一编码（如 {@code major_00_fool}），供前端牌面渲染与知识库检索联动
 */
public record TarotCard(
        int number,
        String name,
        String englishName,
        boolean reversed,
        String keywords,
        String code
) {
    /**
     * 兼容旧五参构造器。
     */
    public TarotCard(int number, String name, String englishName, boolean reversed, String keywords) {
        this(number, name, englishName, reversed, keywords, null);
    }
}
