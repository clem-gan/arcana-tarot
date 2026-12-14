package com.gyp.tarot.model;

/**
 * 塔罗 RAG 知识库索引规模与向量后端统计视图。
 *
 * @param documentCount      文档总数
 * @param cardDocumentCount  牌面解析文档数（78）
 * @param guideDocumentCount 方法论指南文档数
 * @param chunkCount         向量切片总分片数
 * @param embeddingModel     当前使用的向量嵌入模型名
 * @param dimensions         向量维度
 * @param storeType          当前向量存储后端类型
 */
public record TarotKnowledgeStatsView(
        int documentCount,
        int cardDocumentCount,
        int guideDocumentCount,
        int chunkCount,
        String embeddingModel,
        int dimensions,
        String storeType
) {
}
