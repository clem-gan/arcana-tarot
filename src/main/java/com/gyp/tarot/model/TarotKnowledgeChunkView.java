package com.gyp.tarot.model;

/**
 * RAG 知识库语义检索命中的知识分片视图。
 *
 * @param ragDocKey 所属知识文档映射键
 * @param code      关联塔罗牌编码（非单牌指南文档时为 {@code null}）
 * @param title     文档标题（牌名或指南名称）
 * @param section   命中章节名称
 * @param score     向量检索相似度得分
 * @param content   分片正文内容
 */
public record TarotKnowledgeChunkView(
        String ragDocKey,
        String code,
        String title,
        String section,
        double score,
        String content
) {

    /**
     * 兼容旧五参调用的构造器。
     *
     * @param ragDocKey 所属知识文档映射键
     * @param title     文档标题
     * @param section   命中章节名称
     * @param score     向量检索相似度得分
     * @param content   分片正文内容
     */
    public TarotKnowledgeChunkView(
            String ragDocKey,
            String title,
            String section,
            double score,
            String content
    ) {
        this(ragDocKey, null, title, section, score, content);
    }
}
