package com.gyp.tarot.enums;

/**
 * AgentScope 智能体配置、RAG 向量知识库检索与 Markdown 文档解析常量枚举。
 */
public enum RagConstant {

    /**
     * 错误提示：不支持的向量嵌入提供方模板。
     */
    ERROR_UNSUPPORTED_EMBEDDING_PROVIDER("不支持的向量嵌入提供方：%s"),

    /**
     * 错误提示：不支持的向量库存储类型模板。
     */
    ERROR_UNSUPPORTED_VECTOR_STORE("不支持的向量库存储类型：%s"),

    /**
     * 错误提示：不支持的会话存储类型模板。
     */
    ERROR_UNSUPPORTED_SESSION_STORE("不支持的会话存储类型：%s"),

    /**
     * 错误提示：牌面标识为空。
     */
    ERROR_CARD_KEY_BLANK("牌面标识不能为空"),

    /**
     * 错误提示：未找到牌面知识文档模板。
     */
    ERROR_CARD_DOC_NOT_FOUND("未找到对应的牌面知识文档：%s"),

    /**
     * 错误提示：检索关键词为空。
     */
    ERROR_SEARCH_QUERY_BLANK("检索关键词不能为空"),

    /**
     * 错误提示：加载塔罗知识库失败。
     */
    ERROR_LOAD_KNOWLEDGE_FAILED("加载塔罗 RAG 知识库文档失败"),

    /**
     * 错误提示：知识文档缺少 YAML 头模板。
     */
    ERROR_MISSING_FRONTMATTER("知识库文档缺少 YAML Frontmatter: %s"),

    /**
     * 错误提示：知识文档 YAML 头未闭合模板。
     */
    ERROR_UNCLOSED_FRONTMATTER("知识库文档 YAML Frontmatter 未闭合: %s"),

    /**
     * 错误提示：知识文档缺少 rag_doc_key 模板。
     */
    ERROR_MISSING_RAG_DOC_KEY("知识库文档缺少 rag_doc_key: %s"),

    /**
     * 校验提示：向量维度必须为正数。
     */
    ERROR_DIMENSION_POSITIVE("Embedding dimensions must be positive");

    /**
     * AgentScope 智能体配置属性前缀。
     */
    public static final String CONFIG_PREFIX_AGENT = "tarot.agent";

    /**
     * RAG 知识库配置属性前缀。
     */
    public static final String CONFIG_PREFIX_RAG = "tarot.rag";

    /**
     * 默认智能体名称。
     */
    public static final String DEFAULT_AGENT_NAME = "tarot-reader";

    /**
     * 默认大模型提供方：deepseek。
     */
    public static final String PROVIDER_DEEPSEEK = "deepseek";

    /**
     * 大模型或嵌入提供方：dashscope。
     */
    public static final String PROVIDER_DASHSCOPE = "dashscope";

    /**
     * 嵌入模型提供方：openai。
     */
    public static final String PROVIDER_OPENAI = "openai";

    /**
     * 默认本地哈希嵌入提供方：local-hash。
     */
    public static final String PROVIDER_LOCAL_HASH = "local-hash";

    /**
     * 默认 DeepSeek API 基础地址。
     */
    public static final String DEFAULT_DEEPSEEK_BASE_URL = "https://api.deepseek.com";

    /**
     * 默认 DeepSeek 模型名。
     */
    public static final String DEFAULT_DEEPSEEK_MODEL = "deepseek-chat";

    /**
     * 默认 API Key 占位符。
     */
    public static final String DEFAULT_API_KEY_PLACEHOLDER = "sk-placeholder";

    /**
     * 会话或向量存储类型：postgres。
     */
    public static final String STORE_POSTGRES = "postgres";

    /**
     * 向量存储类型：pgvector。
     */
    public static final String STORE_PGVECTOR = "pgvector";

    /**
     * 存储类型：memory。
     */
    public static final String STORE_MEMORY = "memory";

    /**
     * 会话存储类型：file。
     */
    public static final String STORE_FILE = "file";

    /**
     * AgentScope 默认数据库 Schema。
     */
    public static final String DEFAULT_AGENT_SCHEMA = "agentscope";

    /**
     * AgentScope 默认会话表名。
     */
    public static final String DEFAULT_AGENT_TABLE = "agentscope_sessions";

    /**
     * AgentScope 默认文件会话目录。
     */
    public static final String DEFAULT_FILE_DIR = "./data/sessions";

    /**
     * 默认嵌入模型名。
     */
    public static final String DEFAULT_EMBEDDING_MODEL = "text-embedding-v3";

    /**
     * 默认 pgvector 表名。
     */
    public static final String DEFAULT_PGVECTOR_TABLE = "tarot_rag_documents";

    /**
     * 本地特征哈希嵌入模型名前缀。
     */
    public static final String LOCAL_HASH_MODEL_PREFIX = "local-hash-cjk-";

    /**
     * 默认向量维度。
     */
    public static final int DEFAULT_DIMENSIONS = 384;

    /**
     * 默认智能体最大迭代次数。
     */
    public static final int DEFAULT_MAX_ITERS = 1;

    /**
     * 默认是否开启流式响应。
     */
    public static final boolean DEFAULT_STREAM_ENABLED = true;

    /**
     * 默认单次大模型最大输出 Token 上限。
     */
    public static final int DEFAULT_MAX_TOKENS = 650;

    /**
     * 多轮追问滑动窗口默认保留的最近对话轮数。
     */
    public static final int DEFAULT_MAX_HISTORY_ROUNDS = 4;

    /**
     * 小牌阵（1~3 张牌）注入定向牌义摘要的字符上限。
     */
    public static final int COMPACT_REF_LEN_SMALL_SPREAD = 90;

    /**
     * 中牌阵（4~5 张牌）注入定向牌义摘要的字符上限。
     */
    public static final int COMPACT_REF_LEN_MEDIUM_SPREAD = 60;

    /**
     * 小牌阵定向分场景行动指引摘要的字符上限。
     */
    public static final int COMPACT_SCENARIO_LEN = 60;

    /**
     * 默认模型温度系数。
     */
    public static final double DEFAULT_TEMPERATURE = 0.7;

    /**
     * 默认单次检索条数上限。
     */
    public static final int DEFAULT_RETRIEVE_LIMIT = 4;

    /**
     * 默认相似度检索阈值。
     */
    public static final double DEFAULT_SCORE_THRESHOLD = 0.15;

    /**
     * 知识库 Markdown 资源扫描路径通配符。
     */
    public static final String KNOWLEDGE_RESOURCE_PATTERN = "classpath*:knowledge/tarot/**/*.md";

    /**
     * 向量分片批处理大小。
     */
    public static final int INDEX_BATCH_SIZE = 50;

    /**
     * Prompt 注入的知识库参考区块标题。
     */
    public static final String PROMPT_RAG_SECTION_HEADER = "【参考牌面深度解析知识库】";

    /**
     * 文档载荷及 YAML 元数据键：rag_doc_key。
     */
    public static final String KEY_RAG_DOC_KEY = "rag_doc_key";

    /**
     * 文档载荷及 YAML 元数据键：code。
     */
    public static final String KEY_CODE = "code";

    /**
     * YAML 元数据键：card_number。
     */
    public static final String KEY_CARD_NUMBER = "card_number";

    /**
     * YAML 元数据键：arcana_type。
     */
    public static final String KEY_ARCANA_TYPE = "arcana_type";

    /**
     * YAML 元数据键：suit。
     */
    public static final String KEY_SUIT = "suit";

    /**
     * YAML 元数据键：element。
     */
    public static final String KEY_ELEMENT = "element";

    /**
     * YAML 元数据键：astrology。
     */
    public static final String KEY_ASTROLOGY = "astrology";

    /**
     * YAML 元数据键：upright_keywords。
     */
    public static final String KEY_UPRIGHT_KEYWORDS = "upright_keywords";

    /**
     * YAML 元数据键：reversed_keywords。
     */
    public static final String KEY_REVERSED_KEYWORDS = "reversed_keywords";

    /**
     * 文档载荷及 YAML 元数据键：title。
     */
    public static final String KEY_TITLE = "title";

    /**
     * 文档载荷及 YAML 元数据键：section。
     */
    public static final String KEY_SECTION = "section";

    /**
     * 文档载荷及 YAML 元数据键：category。
     */
    public static final String KEY_CATEGORY = "category";

    /**
     * 文档载荷及 YAML 元数据键：chunk_content。
     */
    public static final String KEY_CHUNK_CONTENT = "chunk_content";

    /**
     * 文档载荷键：name_zh。
     */
    public static final String KEY_NAME_ZH = "name_zh";

    /**
     * 文档载荷键：name_en。
     */
    public static final String KEY_NAME_EN = "name_en";

    /**
     * 知识库分类：牌面文档。
     */
    public static final String CATEGORY_CARD = "CARD";

    /**
     * 知识库分类：指南文档。
     */
    public static final String CATEGORY_GUIDE = "GUIDE";

    /**
     * 标准章节标题：牌面意象与象征。
     */
    public static final String SECTION_IMAGERY = "牌面意象与象征";

    /**
     * 标准章节标题：核心牌义与正位解析。
     */
    public static final String SECTION_UPRIGHT = "核心牌义与正位解析";

    /**
     * 标准章节标题：逆位解析与课题。
     */
    public static final String SECTION_REVERSED = "逆位解析与课题";

    /**
     * 标准章节标题：分场景深度指引。
     */
    public static final String SECTION_SCENARIOS = "分场景深度指引";

    /**
     * 标准章节标题：牌面组合与解牌要点。
     */
    public static final String SECTION_COMBINATIONS = "牌面组合与解牌要点";

    /**
     * YAML Frontmatter 起始标记。
     */
    public static final String YAML_START = "---\n";

    /**
     * YAML Frontmatter 结束标记。
     */
    public static final String YAML_END = "\n---\n";

    /**
     * YAML Frontmatter 文件尾结束标记。
     */
    public static final String YAML_END_EOF = "\n---";

    /**
     * Markdown 二级标题前缀。
     */
    public static final String MD_H2_PREFIX = "## ";

    /**
     * 抽牌参考资料标题模板。
     */
    public static final String CARD_REF_HEADER_FORMAT = "【第%d张牌参考资料】%s（%s / %s）\n";

    /**
     * 抽牌参考资料档案元信息模板。
     */
    public static final String CARD_REF_META_FORMAT = "- 档案标识：%s | 占星/元素：%s\n";

    /**
     * 抽牌参考资料关键词模板。
     */
    public static final String CARD_REF_KEYWORDS_FORMAT = "- 本次抽牌关键词：%s\n";

    /**
     * 塔罗牌向量分片索引文本模板。
     */
    public static final String CARD_CHUNK_INDEX_FORMAT = "%s %s %s 正位:%s 逆位:%s %s %s\n%s";

    /**
     * 通用指南向量分片索引文本模板。
     */
    public static final String GUIDE_CHUNK_INDEX_FORMAT = "%s %s\n%s";

    private final String value;

    /**
     * 构造 RAG 常量枚举项。
     *
     * @param value 常量文本值
     */
    RagConstant(String value) {
        this.value = value;
    }

    /**
     * 获取枚举项对应的字符串常量值。
     *
     * @return 字符串常量值
     */
    public String getValue() {
        return value;
    }
}
