package com.gyp.tarot.model;

import java.util.List;

/**
 * 单张塔罗牌的完整结构化 RAG 深度解析文档视图。
 *
 * @param ragDocKey        RAG 知识文档唯一映射键
 * @param code             牌面编码（如 {@code major_00_fool}）
 * @param cardNumber       牌号（0-77）
 * @param nameZh           中文名称
 * @param nameEn           英文名称
 * @param arcanaType       阿卡纳分类
 * @param suit             花色
 * @param element          四元素属性
 * @param astrology        经典占星与象征对应
 * @param uprightKeywords  正位核心关键词
 * @param reversedKeywords 逆位核心关键词
 * @param sections         深度解析章节列表
 */
public record TarotKnowledgeDocView(
        String ragDocKey,
        String code,
        Integer cardNumber,
        String nameZh,
        String nameEn,
        String arcanaType,
        String suit,
        String element,
        String astrology,
        String uprightKeywords,
        String reversedKeywords,
        List<TarotKnowledgeSectionView> sections
) {
}
