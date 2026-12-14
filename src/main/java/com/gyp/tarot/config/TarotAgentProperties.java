package com.gyp.tarot.config;

import com.gyp.tarot.enums.RagConstant;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AgentScope 塔罗占卜智能体配置属性类，绑定 {@code tarot.agent.*} 配置项。
 */
@ConfigurationProperties(prefix = RagConstant.CONFIG_PREFIX_AGENT)
public class TarotAgentProperties {

    /**
     * 智能体名称。
     */
    private String name = RagConstant.DEFAULT_AGENT_NAME;

    /**
     * 大模型提供方（deepseek / dashscope）。
     */
    private String provider = RagConstant.PROVIDER_DEEPSEEK;

    /**
     * 大模型访问密钥。
     */
    private String apiKey = RagConstant.DEFAULT_API_KEY_PLACEHOLDER;

    /**
     * 模型服务基础地址。
     */
    private String baseUrl = RagConstant.DEFAULT_DEEPSEEK_BASE_URL;

    /**
     * 使用的模型标识名。
     */
    private String model = RagConstant.DEFAULT_DEEPSEEK_MODEL;

    /**
     * 生成采样温度。
     */
    private double temperature = RagConstant.DEFAULT_TEMPERATURE;

    /**
     * 智能体最大推演迭代步数。
     */
    private int maxIters = RagConstant.DEFAULT_MAX_ITERS;

    /**
     * 是否开启流式输出。
     */
    private boolean stream = RagConstant.DEFAULT_STREAM_ENABLED;

    /**
     * 单次调用大模型的最大输出 Token 上限。
     */
    private int maxTokens = RagConstant.DEFAULT_MAX_TOKENS;

    /**
     * 多轮追问滑动窗口保留的最近对话轮数。
     */
    private int maxHistoryRounds = RagConstant.DEFAULT_MAX_HISTORY_ROUNDS;

    /**
     * 是否在 ReActAgent 上额外挂载 RAGMode.GENERIC 自动检索（默认关闭以避免与精准定向注入重复）。
     */
    private boolean attachAgentGenericRag = false;

    /**
     * AgentScope 多轮会话持久化配置。
     */
    private Session session = new Session();

    /**
     * 获取智能体名称。
     *
     * @return 智能体名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置智能体名称。
     *
     * @param name 智能体名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取模型提供方。
     *
     * @return 模型提供方
     */
    public String getProvider() {
        return provider;
    }

    /**
     * 设置模型提供方。
     *
     * @param provider 模型提供方
     */
    public void setProvider(String provider) {
        this.provider = provider;
    }

    /**
     * 获取大模型访问密钥。
     *
     * @return API 密钥
     */
    public String getApiKey() {
        return apiKey;
    }

    /**
     * 设置大模型访问密钥。
     *
     * @param apiKey API 密钥
     */
    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    /**
     * 获取模型接口基础地址。
     *
     * @return 基础地址 URL
     */
    public String getBaseUrl() {
        return baseUrl;
    }

    /**
     * 设置模型接口基础地址。
     *
     * @param baseUrl 基础地址 URL
     */
    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /**
     * 获取模型名称。
     *
     * @return 模型名称
     */
    public String getModel() {
        return model;
    }

    /**
     * 设置模型名称。
     *
     * @param model 模型名称
     */
    public void setModel(String model) {
        this.model = model;
    }

    /**
     * 获取生成温度参数。
     *
     * @return 温度系数
     */
    public double getTemperature() {
        return temperature;
    }

    /**
     * 设置生成温度参数。
     *
     * @param temperature 温度系数
     */
    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }

    /**
     * 获取最大迭代次数。
     *
     * @return 最大迭代次数
     */
    public int getMaxIters() {
        return maxIters;
    }

    /**
     * 设置最大迭代次数。
     *
     * @param maxIters 最大迭代次数
     */
    public void setMaxIters(int maxIters) {
        this.maxIters = maxIters;
    }

    /**
     * 获取是否开启流式响应。
     *
     * @return 是否流式输出
     */
    public boolean isStream() {
        return stream;
    }

    /**
     * 设置是否开启流式响应。
     *
     * @param stream 是否流式输出
     */
    public void setStream(boolean stream) {
        this.stream = stream;
    }

    /**
     * 获取单次模型最大输出 Token 上限。
     *
     * @return 最大输出 Token 数
     */
    public int getMaxTokens() {
        return maxTokens;
    }

    /**
     * 设置单次模型最大输出 Token 上限。
     *
     * @param maxTokens 最大输出 Token 数
     */
    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
    }

    /**
     * 获取多轮追问滑动窗口保留的最近对话轮数。
     *
     * @return 最大保留历史轮数
     */
    public int getMaxHistoryRounds() {
        return maxHistoryRounds;
    }

    /**
     * 设置多轮追问滑动窗口保留的最近对话轮数。
     *
     * @param maxHistoryRounds 最大保留历史轮数
     */
    public void setMaxHistoryRounds(int maxHistoryRounds) {
        this.maxHistoryRounds = maxHistoryRounds;
    }

    /**
     * 获取是否在智能体层挂载通用 RAG 检索。
     *
     * @return 是否启用通用 RAG 检索
     */
    public boolean isAttachAgentGenericRag() {
        return attachAgentGenericRag;
    }

    /**
     * 设置是否在智能体层挂载通用 RAG 检索。
     *
     * @param attachAgentGenericRag 是否启用通用 RAG 检索
     */
    public void setAttachAgentGenericRag(boolean attachAgentGenericRag) {
        this.attachAgentGenericRag = attachAgentGenericRag;
    }

    /**
     * 获取会话存储子配置。
     *
     * @return 会话存储配置对象
     */
    public Session getSession() {
        return session;
    }

    /**
     * 设置会话存储子配置。
     *
     * @param session 会话存储配置对象
     */
    public void setSession(Session session) {
        this.session = session == null ? new Session() : session;
    }

    /**
     * AgentScope 会话状态存储配置。
     */
    public static class Session {

        /**
         * 会话存储后端类型（postgres / file / memory）。
         */
        private String storeType = RagConstant.STORE_POSTGRES;

        /**
         * PostgreSQL 状态表所属 Schema。
         */
        private String postgresSchema = RagConstant.DEFAULT_AGENT_SCHEMA;

        /**
         * PostgreSQL 会话状态表名。
         */
        private String postgresTable = RagConstant.DEFAULT_AGENT_TABLE;

        /**
         * 文件存储模式下的目录路径。
         */
        private String fileDir = RagConstant.DEFAULT_FILE_DIR;

        /**
         * 获取会话存储后端类型。
         *
         * @return 存储类型
         */
        public String getStoreType() {
            return storeType;
        }

        /**
         * 设置会话存储后端类型。
         *
         * @param storeType 存储类型
         */
        public void setStoreType(String storeType) {
            this.storeType = storeType;
        }

        /**
         * 获取 PostgreSQL Schema 名称。
         *
         * @return Schema 名称
         */
        public String getPostgresSchema() {
            return postgresSchema;
        }

        /**
         * 设置 PostgreSQL Schema 名称。
         *
         * @param postgresSchema Schema 名称
         */
        public void setPostgresSchema(String postgresSchema) {
            this.postgresSchema = postgresSchema;
        }

        /**
         * 获取 PostgreSQL 状态表名。
         *
         * @return 状态表名
         */
        public String getPostgresTable() {
            return postgresTable;
        }

        /**
         * 设置 PostgreSQL 状态表名。
         *
         * @param postgresTable 状态表名
         */
        public void setPostgresTable(String postgresTable) {
            this.postgresTable = postgresTable;
        }

        /**
         * 获取文件会话目录路径。
         *
         * @return 文件目录路径
         */
        public String getFileDir() {
            return fileDir;
        }

        /**
         * 设置文件会话目录路径。
         *
         * @param fileDir 文件目录路径
         */
        public void setFileDir(String fileDir) {
            this.fileDir = fileDir;
        }
    }
}
