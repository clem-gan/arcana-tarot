package com.gyp.tarot.config;

import com.gyp.tarot.enums.RagConstant;
import com.gyp.tarot.rag.LocalHashEmbeddingModel;
import io.agentscope.core.embedding.EmbeddingModel;
import io.agentscope.core.embedding.dashscope.DashScopeTextEmbedding;
import io.agentscope.core.embedding.openai.OpenAITextEmbedding;
import io.agentscope.core.rag.exception.VectorStoreException;
import io.agentscope.core.rag.knowledge.SimpleKnowledge;
import io.agentscope.core.rag.store.InMemoryStore;
import io.agentscope.core.rag.store.PgVectorStore;
import io.agentscope.core.rag.store.VDBStoreBase;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Locale;

/**
 * AgentScope RAG 知识库装配配置类，负责初始化可插拔的 {@link EmbeddingModel}、
 * {@link VDBStoreBase}（内存向量库 / pgvector）及 {@link SimpleKnowledge}。
 */
@Configuration
@EnableConfigurationProperties(TarotRagProperties.class)
public class RagConfig {

    /**
     * 构建向量嵌入模型 Bean（默认 {@code local-hash} 零依赖模型，支持切换 DashScope / OpenAI）。
     *
     * @param properties RAG 配置属性
     * @return 向量嵌入模型实例
     */
    @Bean
    @ConditionalOnMissingBean(EmbeddingModel.class)
    public EmbeddingModel tarotEmbeddingModel(TarotRagProperties properties) {
        String provider = properties.getEmbeddingProvider() == null
                ? RagConstant.PROVIDER_LOCAL_HASH
                : properties.getEmbeddingProvider().trim().toLowerCase(Locale.ROOT);
        return switch (provider) {
            case RagConstant.PROVIDER_DASHSCOPE -> DashScopeTextEmbedding.builder()
                    .apiKey(properties.getEmbeddingApiKey())
                    .modelName(properties.getEmbeddingModel())
                    .dimensions(properties.getDimensions())
                    .build();
            case RagConstant.PROVIDER_OPENAI -> {
                OpenAITextEmbedding.Builder builder = OpenAITextEmbedding.builder()
                        .apiKey(properties.getEmbeddingApiKey())
                        .modelName(properties.getEmbeddingModel())
                        .dimensions(properties.getDimensions());
                if (properties.getEmbeddingBaseUrl() != null && !properties.getEmbeddingBaseUrl().isBlank()) {
                    builder.baseUrl(properties.getEmbeddingBaseUrl().trim());
                }
                yield builder.build();
            }
            case RagConstant.PROVIDER_LOCAL_HASH -> new LocalHashEmbeddingModel(properties.getDimensions());
            default -> throw new IllegalArgumentException(
                    RagConstant.ERROR_UNSUPPORTED_EMBEDDING_PROVIDER.getValue().formatted(properties.getEmbeddingProvider())
            );
        };
    }

    /**
     * 构建向量存储后端 Bean（默认 {@code memory}，生产开启 pgvector 扩展后可切换 {@code pgvector}）。
     *
     * @param properties             RAG 配置属性
     * @param dataSourcePropertiesProvider 数据源配置提供器
     * @return 向量数据库存储后端
     * @throws VectorStoreException 当向量存储初始化失败时抛出
     */
    @Bean
    @ConditionalOnMissingBean(VDBStoreBase.class)
    public VDBStoreBase tarotVectorStore(
            TarotRagProperties properties,
            ObjectProvider<DataSourceProperties> dataSourcePropertiesProvider
    ) throws VectorStoreException {
        String storeType = properties.getStoreType() == null
                ? RagConstant.STORE_MEMORY
                : properties.getStoreType().trim().toLowerCase(Locale.ROOT);
        return switch (storeType) {
            case RagConstant.STORE_PGVECTOR -> {
                DataSourceProperties ds = dataSourcePropertiesProvider.getObject();
                yield PgVectorStore.builder()
                        .jdbcUrl(ds.getUrl())
                        .username(ds.getUsername())
                        .password(ds.getPassword())
                        .schema(properties.getPgvectorSchema())
                        .tableName(properties.getPgvectorTable())
                        .dimensions(properties.getDimensions())
                        .build();
            }
            case RagConstant.STORE_MEMORY -> InMemoryStore.builder()
                    .dimensions(properties.getDimensions())
                    .build();
            default -> throw new IllegalArgumentException(
                    RagConstant.ERROR_UNSUPPORTED_VECTOR_STORE.getValue().formatted(properties.getStoreType())
            );
        };
    }

    /**
     * 装配 AgentScope {@link SimpleKnowledge} 知识库实例。
     *
     * @param tarotEmbeddingModel 向量嵌入模型
     * @param tarotVectorStore    向量存储后端
     * @return {@link SimpleKnowledge} 实例
     */
    @Bean
    @ConditionalOnMissingBean(SimpleKnowledge.class)
    public SimpleKnowledge tarotKnowledge(EmbeddingModel tarotEmbeddingModel, VDBStoreBase tarotVectorStore) {
        return SimpleKnowledge.builder()
                .embeddingModel(tarotEmbeddingModel)
                .embeddingStore(tarotVectorStore)
                .build();
    }
}
