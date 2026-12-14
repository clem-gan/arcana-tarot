package com.gyp.tarot.model;

/**
 * 塔罗知识库文档单个解析章节视图。
 *
 * @param title   章节标题
 * @param content 章节正文内容
 */
public record TarotKnowledgeSectionView(
        String title,
        String content
) {
}
