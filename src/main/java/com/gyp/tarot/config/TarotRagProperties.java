package com.gyp.tarot.config;

import com.gyp.tarot.enums.RagConstant;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 塔罗牌面深度解析 RAG 知识库配置属性类，绑定 {@code tarot.rag.*}。
 */
@ConfigurationProperties(prefix = RagConstant.CONFIG_PREFIX_RAG)
public class TarotRagProperties {

    /**
     * 是否开启 RAG 向量知识库索引与检索。
     */
    private boolean enabled = true;

    /**
     * 向量嵌入模型提供方（local-hash / dashscope / openai）。
     */
    private String embeddingProvider = RagConstant.PROVIDER_LOCAL_HASH;

    /**
     * 外部嵌入模型 API 密钥。
     */
    private String embeddingApiKey = "";

    /**
     * 自定义兼容 OpenAI 的嵌入服务地址。
     */
    private String embeddingBaseUrl = "";

    /**
     * 嵌入模型名称。
     */
    private String embeddingModel = RagConstant.DEFAULT_EMBEDDING_MODEL;

    /**
     * 向量维度大小。
     */
    private int dimensions = RagConstant.DEFAULT_DIMENSIONS;

    /**
     * 向量库存储后端类型（memory / pgvector）。
     */
    private String storeType = RagConstant.STORE_MEMORY;

    /**
     * pgvector 所在数据库 Schema。
     */
    private String pgvectorSchema = RagConstant.DEFAULT_AGENT_SCHEMA;

    /**
     * pgvector 向量存储表名。
     */
    private String pgvectorTable = RagConstant.DEFAULT_PGVECTOR_TABLE;

    /**
     * 单次语义检索返回的最大文档分片数。
     */
    private int retrieveLimit = RagConstant.DEFAULT_RETRIEVE_LIMIT;

    /**
     * 语义检索最小相似度阈值。
     */
    private double scoreThreshold = RagConstant.DEFAULT_SCORE_THRESHOLD;

    /**
     * 获取是否开启 RAG。
     *
     * @return 是否开启
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 设置是否开启 RAG。
     *
     * @param enabled 是否开启
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 获取向量嵌入提供方。
     *
     * @return 嵌入提供方
     */
    public String getEmbeddingProvider() {
        return embeddingProvider;
    }

    /**
     * 设置向量嵌入提供方。
     *
     * @param embeddingProvider 嵌入提供方
     */
    public void setEmbeddingProvider(String embeddingProvider) {
        this.embeddingProvider = embeddingProvider;
    }

    /**
     * 获取嵌入模型密钥。
     *
     * @return API 密钥
     */
    public String getEmbeddingApiKey() {
        return embeddingApiKey;
    }

    /**
     * 设置嵌入模型密钥。
     *
     * @param embeddingApiKey API 密钥
     */
    public void setEmbeddingApiKey(String embeddingApiKey) {
        this.embeddingApiKey = embeddingApiKey;
    }

    /**
     * 获取嵌入模型服务基础地址。
     *
     * @return 基础地址
     */
    public String getEmbeddingBaseUrl() {
        return embeddingBaseUrl;
    }

    /**
     * 设置嵌入模型服务基础地址。
     *
     * @param embeddingBaseUrl 基础地址
     */
    public void setEmbeddingBaseUrl(String embeddingBaseUrl) {
        this.embeddingBaseUrl = embeddingBaseUrl;
    }

    /**
     * 获取嵌入模型名称。
     *
     * @return 模型名称
     */
    public String getEmbeddingModel() {
        return embeddingModel;
    }

    /**
     * 设置嵌入模型名称。
     *
     * @param embeddingModel 模型名称
     */
    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    /**
     * 获取向量维度。
     *
     * @return 维度值
     */
    public int getDimensions() {
        return dimensions;
    }

    /**
     * 设置向量维度。
     *
     * @param dimensions 维度值
     */
    public void setDimensions(int dimensions) {
        this.dimensions = dimensions;
    }

    /**
     * 获取向量存储后端类型。
     *
     * @return 存储后端类型
     */
    public String getStoreType() {
        return storeType;
    }

    /**
     * 设置向量存储后端类型。
     *
     * @param storeType 存储后端类型
     */
    public void setStoreType(String storeType) {
        this.storeType = storeType;
    }

    /**
     * 获取 pgvector 数据库 Schema。
     *
     * @return Schema 名称
     */
    public String getPgvectorSchema() {
        return pgvectorSchema;
    }

    /**
     * 设置 pgvector 数据库 Schema。
     *
     * @param pgvectorSchema Schema 名称
     */
    public void setPgvectorSchema(String pgvectorSchema) {
        this.pgvectorSchema = pgvectorSchema;
    }

    /**
     * 获取 pgvector 表名。
     *
     * @return 表名
     */
    public String getPgvectorTable() {
        return pgvectorTable;
    }

    /**
     * 设置 pgvector 表名。
     *
     * @param pgvectorTable 表名
     */
    public void setPgvectorTable(String pgvectorTable) {
        this.pgvectorTable = pgvectorTable;
    }

    /**
     * 获取检索条数上限。
     *
     * @return 返回条数上限
     */
    public int getRetrieveLimit() {
        return retrieveLimit;
    }

    /**
     * 设置检索条数上限。
     *
     * @param retrieveLimit 返回条数上限
     */
    public void setRetrieveLimit(int retrieveLimit) {
        this.retrieveLimit = retrieveLimit;
    }

    /**
     * 获取相似度阈值。
     *
     * @return 相似度阈值
     */
    public double getScoreThreshold() {
        return scoreThreshold;
    }

    /**
     * 设置相似度阈值。
     *
     * @param scoreThreshold 相似度阈值
     */
    public void setScoreThreshold(double scoreThreshold) {
        this.scoreThreshold = scoreThreshold;
    }
}
