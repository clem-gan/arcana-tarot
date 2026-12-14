package com.gyp.tarot.config;

import com.gyp.tarot.enums.AgentConstant;
import com.gyp.tarot.enums.RagConstant;
import com.gyp.tarot.rag.TarotContextWindowHook;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.Model;
import io.agentscope.core.rag.RAGMode;
import io.agentscope.core.rag.knowledge.SimpleKnowledge;
import io.agentscope.core.rag.model.RetrieveConfig;
import io.agentscope.core.state.AgentStateStore;
import io.agentscope.core.state.ConflictPolicy;
import io.agentscope.core.state.InMemoryAgentStateStore;
import io.agentscope.core.state.JsonFileAgentStateStore;
import io.agentscope.extensions.model.dashscope.DashScopeChatModel;
import io.agentscope.extensions.model.openai.OpenAIChatModel;
import io.agentscope.extensions.model.openai.compat.deepseek.DeepSeekFormatter;
import io.agentscope.extensions.postgresql.state.PostgresAgentStateStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.util.Locale;

/**
 * AgentScope 智能体装配配置类，负责初始化大模型客户端、会话状态存储及挂载 RAG 知识库的单例 {@link ReActAgent}。
 */
@Configuration
@EnableConfigurationProperties({TarotAgentProperties.class, TarotRagProperties.class})
public class AiConfig {

    /**
     * 构建并注册 AgentScope {@link Model} Bean（默认使用 DeepSeek，支持切换 DashScope）。
     *
     * @param properties 智能体配置属性
     * @return 大模型客户端实例
     */
    @Bean
    @ConditionalOnMissingBean(Model.class)
    public Model tarotModel(TarotAgentProperties properties) {
        GenerateOptions options = buildGenerateOptions(properties);
        if (RagConstant.PROVIDER_DASHSCOPE.equalsIgnoreCase(properties.getProvider())) {
            return DashScopeChatModel.builder()
                    .apiKey(properties.getApiKey())
                    .modelName(properties.getModel())
                    .stream(properties.isStream())
                    .defaultOptions(options)
                    .build();
        }
        return OpenAIChatModel.builder()
                .apiKey(properties.getApiKey())
                .baseUrl(properties.getBaseUrl())
                .modelName(properties.getModel())
                .stream(properties.isStream())
                .formatter(new DeepSeekFormatter())
                .nativeStructuredOutput(false)
                .generateOptions(options)
                .build();
    }

    /**
     * 构建并注册 AgentScope {@link AgentStateStore}，用于按 {@code (userId, sessionId)} 隔离并持久化多轮会话状态。
     *
     * @param properties         智能体配置属性
     * @param dataSourceProvider 数据源延迟提供器
     * @return 会话状态存储实现
     */
    @Bean
    @ConditionalOnMissingBean(AgentStateStore.class)
    public AgentStateStore agentStateStore(
            TarotAgentProperties properties,
            ObjectProvider<DataSource> dataSourceProvider
    ) {
        TarotAgentProperties.Session session = properties.getSession();
        String storeType = session.getStoreType() == null
                ? RagConstant.STORE_POSTGRES
                : session.getStoreType().trim().toLowerCase(Locale.ROOT);
        return switch (storeType) {
            case RagConstant.STORE_POSTGRES -> {
                DataSource dataSource = dataSourceProvider.getObject();
                yield PostgresAgentStateStore.builder(dataSource)
                        .schemaName(session.getPostgresSchema())
                        .tableName(session.getPostgresTable())
                        .createIfNotExist(true)
                        .build();
            }
            case RagConstant.STORE_FILE -> new JsonFileAgentStateStore(Path.of(session.getFileDir()));
            case RagConstant.STORE_MEMORY -> new InMemoryAgentStateStore();
            default -> throw new IllegalArgumentException(
                    RagConstant.ERROR_UNSUPPORTED_SESSION_STORE.getValue().formatted(session.getStoreType())
            );
        };
    }

    /**
     * 构建并注册单例 {@link ReActAgent} Bean，挂载 {@link SimpleKnowledge} 增强多轮解牌与追问上下文。
     *
     * @param properties        智能体配置属性
     * @param ragProperties     RAG 检索配置属性
     * @param tarotModel        大模型客户端
     * @param agentStateStore   会话状态存储
     * @param knowledgeProvider 知识库 Bean 提供器
     * @return 装配完成的 {@link ReActAgent} 实例
     */
    @Bean(destroyMethod = "close")
    public ReActAgent tarotAgent(
            TarotAgentProperties properties,
            TarotRagProperties ragProperties,
            Model tarotModel,
            AgentStateStore agentStateStore,
            ObjectProvider<SimpleKnowledge> knowledgeProvider
    ) {
        ReActAgent.Builder builder = ReActAgent.builder()
                .name(properties.getName())
                .sysPrompt(AgentConstant.TAROT_SYSTEM_PROMPT.getValue())
                .model(tarotModel)
                .generateOptions(buildGenerateOptions(properties))
                .hook(new TarotContextWindowHook(properties.getMaxHistoryRounds()))
                .stateStore(agentStateStore)
                .conflictPolicy(ConflictPolicy.APPEND_MERGE)
                .maxIters(properties.getMaxIters());

        SimpleKnowledge knowledge = knowledgeProvider.getIfAvailable();
        if (properties.isAttachAgentGenericRag() && ragProperties.isEnabled() && knowledge != null) {
            builder.knowledge(knowledge)
                    .ragMode(RAGMode.GENERIC)
                    .retrieveConfig(RetrieveConfig.builder()
                            .limit(ragProperties.getRetrieveLimit())
                            .scoreThreshold(ragProperties.getScoreThreshold())
                            .build());
        }
        return builder.build();
    }

    /**
     * 统一构建模型采样参数，包含温度、流式开关及单次最大输出 Token 硬上限。
     *
     * @param properties 智能体配置属性
     * @return 生成选项对象
     */
    private GenerateOptions buildGenerateOptions(TarotAgentProperties properties) {
        GenerateOptions.Builder optBuilder = GenerateOptions.builder()
                .temperature(properties.getTemperature())
                .stream(properties.isStream());
        if (properties.getMaxTokens() > 0) {
            optBuilder.maxTokens(properties.getMaxTokens());
        }
        return optBuilder.build();
    }
}
