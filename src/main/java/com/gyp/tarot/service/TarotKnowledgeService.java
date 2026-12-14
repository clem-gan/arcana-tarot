package com.gyp.tarot.service;

import com.gyp.tarot.config.TarotRagProperties;
import com.gyp.tarot.entity.TarotCardEntity;
import com.gyp.tarot.enums.AgentConstant;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.enums.RagConstant;
import com.gyp.tarot.model.TarotKnowledgeChunkView;
import com.gyp.tarot.model.TarotKnowledgeDocView;
import com.gyp.tarot.model.TarotKnowledgeSectionView;
import com.gyp.tarot.model.TarotKnowledgeStatsView;
import com.gyp.tarot.service.TarotDeckService.DrawnCard;
import io.agentscope.core.embedding.EmbeddingModel;
import io.agentscope.core.message.TextBlock;
import io.agentscope.core.rag.knowledge.SimpleKnowledge;
import io.agentscope.core.rag.model.Document;
import io.agentscope.core.rag.model.DocumentMetadata;
import io.agentscope.core.rag.model.RetrieveConfig;
import io.agentscope.core.rag.store.InMemoryStore;
import io.agentscope.core.rag.store.VDBStoreBase;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 塔罗牌面深度解析 RAG 知识库服务。
 * <p>
 * 负责加载 {@code classpath*:knowledge/tarot/**&#47;*.md} 中的 78 张塔罗牌深度文档与解牌方法论指南，
 * 装配并同步至 AgentScope {@link SimpleKnowledge} 向量知识库，同时提供精确的 {@code rag_doc_key}
 * 参考文本拼装与语义检索能力。
 */
@Service
public class TarotKnowledgeService {

    /**
     * 日志记录器。
     */
    private static final Logger log = LoggerFactory.getLogger(TarotKnowledgeService.class);

    /**
     * AgentScope 知识库核心实例。
     */
    private final SimpleKnowledge knowledge;

    /**
     * 向量数据库存储后端。
     */
    private final VDBStoreBase vectorStore;

    /**
     * 向量嵌入模型。
     */
    private final EmbeddingModel embeddingModel;

    /**
     * RAG 检索配置属性。
     */
    private final TarotRagProperties ragProperties;

    /**
     * 安全 SQL 标识符校验正则（用于清理 pgvector 向量表）。
     */
    private static final Pattern SAFE_SQL_IDENTIFIER = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*$");

    /**
     * 类路径资源模式解析器。
     */
    private final ResourcePatternResolver resourcePatternResolver;

    /**
     * 可选数据源提供器（用于 pgvector 重建索引前清理旧向量分片）。
     */
    private final ObjectProvider<DataSource> dataSourceProvider;

    /**
     * 线程安全的不可变知识库索引快照。
     */
    private volatile KnowledgeSnapshot snapshot = new KnowledgeSnapshot(Map.of(), Map.of(), 0, 0, 0);

    /**
     * 构造塔罗 RAG 知识库服务（兼容无数据源五参调用）。
     *
     * @param knowledge               AgentScope 知识库
     * @param vectorStore             向量存储后端
     * @param embeddingModel          向量嵌入模型
     * @param ragProperties           RAG 配置属性
     * @param resourcePatternResolver 资源扫描解析器
     */
    public TarotKnowledgeService(
            SimpleKnowledge knowledge,
            VDBStoreBase vectorStore,
            EmbeddingModel embeddingModel,
            TarotRagProperties ragProperties,
            ResourcePatternResolver resourcePatternResolver
    ) {
        this(knowledge, vectorStore, embeddingModel, ragProperties, resourcePatternResolver, null);
    }

    /**
     * 构造塔罗 RAG 知识库服务。
     *
     * @param knowledge               AgentScope 知识库
     * @param vectorStore             向量存储后端
     * @param embeddingModel          向量嵌入模型
     * @param ragProperties           RAG 配置属性
     * @param resourcePatternResolver 资源扫描解析器
     * @param dataSourceProvider      可选数据源提供器
     */
    @Autowired
    public TarotKnowledgeService(
            SimpleKnowledge knowledge,
            VDBStoreBase vectorStore,
            EmbeddingModel embeddingModel,
            TarotRagProperties ragProperties,
            ResourcePatternResolver resourcePatternResolver,
            ObjectProvider<DataSource> dataSourceProvider
    ) {
        this.knowledge = knowledge;
        this.vectorStore = vectorStore;
        this.embeddingModel = embeddingModel;
        this.ragProperties = ragProperties;
        this.resourcePatternResolver = resourcePatternResolver;
        this.dataSourceProvider = dataSourceProvider;
    }

    /**
     * 应用启动时自动加载 Markdown 知识文档并初始化向量索引。
     */
    @PostConstruct
    public void init() {
        reindex();
    }

    /**
     * 重新扫描类路径下的全部知识库文档并刷新向量库索引。
     *
     * @return 最新知识库统计信息
     */
    public synchronized TarotKnowledgeStatsView reindex() {
        List<ParsedKnowledgeDoc> docs = loadAllDocuments();
        Map<String, ParsedKnowledgeDoc> docsByKey = new LinkedHashMap<>();
        Map<String, ParsedKnowledgeDoc> docsByCode = new LinkedHashMap<>();
        int cardDocs = 0;
        int guideDocs = 0;

        List<Document> allChunks = new ArrayList<>();
        for (ParsedKnowledgeDoc doc : docs) {
            docsByKey.put(doc.ragDocKey().toLowerCase(Locale.ROOT), doc);
            if (doc.code() != null && !doc.code().isBlank()) {
                docsByCode.put(doc.code().toLowerCase(Locale.ROOT), doc);
                cardDocs++;
            } else {
                guideDocs++;
            }

            List<TarotKnowledgeSectionView> sections = doc.sections();
            for (int i = 0; i < sections.size(); i++) {
                TarotKnowledgeSectionView section = sections.get(i);
                String chunkText = buildChunkText(doc, section);
                Map<String, Object> payload = new HashMap<>();
                payload.put(RagConstant.KEY_RAG_DOC_KEY, doc.ragDocKey());
                payload.put(RagConstant.KEY_TITLE, doc.title());
                payload.put(RagConstant.KEY_SECTION, section.title());
                payload.put(RagConstant.KEY_CATEGORY, doc.category());
                payload.put(RagConstant.KEY_CHUNK_CONTENT, section.content());
                if (doc.code() != null && !doc.code().isBlank()) {
                    payload.put(RagConstant.KEY_CODE, doc.code());
                    payload.put(RagConstant.KEY_NAME_ZH, doc.nameZh());
                    payload.put(RagConstant.KEY_NAME_EN, doc.nameEn());
                }

                DocumentMetadata metadata = DocumentMetadata.builder()
                        .content(TextBlock.builder().text(chunkText).build())
                        .docId(doc.ragDocKey())
                        .chunkId(String.valueOf(i))
                        .payload(payload)
                        .build();
                allChunks.add(new Document(metadata));
            }
        }

        if (ragProperties.isEnabled()) {
            if (vectorStore instanceof InMemoryStore inMemoryStore) {
                inMemoryStore.clear();
            } else if (RagConstant.STORE_PGVECTOR.equalsIgnoreCase(ragProperties.getStoreType())) {
                clearPgVectorTableSafely();
            }
            for (int start = 0; start < allChunks.size(); start += RagConstant.INDEX_BATCH_SIZE) {
                int end = Math.min(start + RagConstant.INDEX_BATCH_SIZE, allChunks.size());
                knowledge.addDocuments(allChunks.subList(start, end)).block();
            }
        }

        this.snapshot = new KnowledgeSnapshot(
                Map.copyOf(docsByKey),
                Map.copyOf(docsByCode),
                cardDocs,
                guideDocs,
                allChunks.size()
        );
        log.info("Loaded {} tarot knowledge docs ({} cards, {} guides) into {} chunks (store={}, model={})",
                docs.size(), cardDocs, guideDocs, allChunks.size(),
                ragProperties.getStoreType(), embeddingModel.getModelName());
        return getStats();
    }

    /**
     * 按牌编码（如 {@code major_00_fool}）或 {@code rag_doc_key}（如 {@code tarot/major/00-the-fool}）
     * 查询单张塔罗牌的完整结构化知识文档。
     *
     * @param codeOrRagDocKey 牌面编码或知识文档键
     * @return 牌面深度知识文档视图
     */
    public TarotKnowledgeDocView getCardKnowledge(String codeOrRagDocKey) {
        if (codeOrRagDocKey == null || codeOrRagDocKey.isBlank()) {
            throw new IllegalArgumentException(RagConstant.ERROR_CARD_KEY_BLANK.getValue());
        }
        String key = codeOrRagDocKey.trim().toLowerCase(Locale.ROOT);
        KnowledgeSnapshot current = this.snapshot;
        ParsedKnowledgeDoc doc = current.docsByCode().get(key);
        if (doc == null) {
            doc = current.docsByKey().get(key);
        }
        if (doc == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    RagConstant.ERROR_CARD_DOC_NOT_FOUND.getValue().formatted(codeOrRagDocKey)
            );
        }
        return doc.toDocView();
    }

    /**
     * 按牌数与提问主题精准精简生成 RAG 参考上下文，大幅降低输入 Token 消耗：
     * - 6~10 张大牌阵（如凯尔特十字）：不再拼长文，主 Prompt 已有牌名/牌位/关键词；
     * - 4~5 张牌阵：每张牌仅附当前抽中正/逆位的核心义摘要（≤60 字）；
     * - 1~3 张小牌阵：每张牌仅附当前抽中正/逆位核心摘要（≤90 字）+ 匹配问题场景的 1 条指引（≤60 字）。
     *
     * @param drawnCards 本次抽取的有序牌列表
     * @param question   用户提问文本（用于定向匹配场景指引）
     * @return 精简后的定向参考文本
     */
    public String buildCompactDrawnCardsReference(List<DrawnCard> drawnCards, String question) {
        if (drawnCards == null || drawnCards.isEmpty() || drawnCards.size() >= 6) {
            return "";
        }
        KnowledgeSnapshot current = this.snapshot;
        int maxMeaningChars = drawnCards.size() <= 3
                ? RagConstant.COMPACT_REF_LEN_SMALL_SPREAD
                : RagConstant.COMPACT_REF_LEN_MEDIUM_SPREAD;
        String scenarioCategory = drawnCards.size() <= 3 ? detectScenarioCategory(question) : null;

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < drawnCards.size(); i++) {
            DrawnCard drawn = drawnCards.get(i);
            ParsedKnowledgeDoc doc = findDocForCard(current, drawn.entity());
            if (doc == null) {
                continue;
            }
            String orientTitle = drawn.reversed() ? RagConstant.SECTION_REVERSED : RagConstant.SECTION_UPRIGHT;
            String orientLabel = drawn.reversed()
                    ? AgentConstant.ORIENTATION_REVERSED.getValue()
                    : AgentConstant.ORIENTATION_UPRIGHT.getValue();
            String coreText = compactExcerpt(doc.sectionMap().get(orientTitle), maxMeaningChars);
            String scenarioText = scenarioCategory != null
                    ? extractMatchingScenario(doc.sectionMap().get(RagConstant.SECTION_SCENARIOS), scenarioCategory)
                    : "";
            if (coreText.isEmpty() && scenarioText.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(i + 1).append(". ").append(doc.nameZh()).append('(').append(orientLabel).append(")：")
                    .append(coreText);
            if (!scenarioText.isEmpty()) {
                sb.append("；指引：").append(scenarioText);
            }
        }
        return sb.toString();
    }

    /**
     * 按提问关键词定位最匹配的塔罗分场景指引类别。
     *
     * @param question 用户提问
     * @return 场景类别关键词（感情/事业/财务/身心）
     */
    private String detectScenarioCategory(String question) {
        if (question == null || question.isBlank()) {
            return "身心";
        }
        String q = question.toLowerCase(Locale.ROOT);
        if (q.contains("感情") || q.contains("恋爱") || q.contains("喜欢") || q.contains("复合")
                || q.contains("婚姻") || q.contains("暧昧") || q.contains("对象") || q.contains("伴侣")
                || q.contains("桃花") || q.contains("情感")) {
            return "感情";
        }
        if (q.contains("工作") || q.contains("事业") || q.contains("职场") || q.contains("跳槽")
                || q.contains("转行") || q.contains("学业") || q.contains("考试") || q.contains("面试")
                || q.contains("项目") || q.contains("创业") || q.contains("升职")) {
            return "事业";
        }
        if (q.contains("钱") || q.contains("财") || q.contains("投资") || q.contains("收入")
                || q.contains("理财") || q.contains("生意") || q.contains("薪资") || q.contains("副业")) {
            return "财务";
        }
        return "身心";
    }

    /**
     * 从分场景章节中提取与目标类别匹配的单条精简指引。
     *
     * @param scenariosSection 分场景章节全文
     * @param category         场景关键词
     * @return 精简后的单条指引（未命中则返回空串）
     */
    private String extractMatchingScenario(String scenariosSection, String category) {
        if (scenariosSection == null || scenariosSection.isBlank() || category == null) {
            return "";
        }
        for (String rawLine : scenariosSection.split("\\R")) {
            String line = rawLine.trim();
            if (line.contains(category)) {
                String cleaned = line.replaceFirst("^[-*•]\\s*", "").replace("**", "");
                int colonIdx = cleaned.indexOf('：');
                if (colonIdx > 0 && colonIdx + 1 < cleaned.length()) {
                    cleaned = cleaned.substring(colonIdx + 1).trim();
                }
                return compactExcerpt(cleaned, RagConstant.COMPACT_SCENARIO_LEN);
            }
        }
        return "";
    }

    /**
     * 清理 Markdown 加粗与多余空白并截断为紧凑摘要文本。
     *
     * @param text     原始章节文本
     * @param maxChars 最大保留字符数
     * @return 紧凑摘要文本
     */
    private String compactExcerpt(String text, int maxChars) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String normalized = text.replace("**", "").replaceAll("\\s+", " ").trim();
        if (normalized.length() <= maxChars) {
            return normalized;
        }
        String slice = normalized.substring(0, maxChars);
        int lastPeriod = slice.lastIndexOf('。');
        if (lastPeriod >= maxChars / 2) {
            return slice.substring(0, lastPeriod + 1);
        }
        return slice + "...";
    }

    /**
     * 为单次抽牌结果精确拼装权威的 RAG 牌面深度解析上下文，直接注入解牌 Prompt。
     *
     * @param drawnCards 本次抽取的有序牌列表
     * @return 结构化牌面深度参考文本
     */
    public String buildDrawnCardsReference(List<DrawnCard> drawnCards) {
        if (drawnCards == null || drawnCards.isEmpty()) {
            return "";
        }
        KnowledgeSnapshot current = this.snapshot;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < drawnCards.size(); i++) {
            DrawnCard drawn = drawnCards.get(i);
            TarotCardEntity entity = drawn.entity();
            ParsedKnowledgeDoc doc = findDocForCard(current, entity);
            if (doc == null) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("\n\n");
            }
            String orientation = drawn.reversed()
                    ? AgentConstant.ORIENTATION_REVERSED.getValue()
                    : AgentConstant.ORIENTATION_UPRIGHT.getValue();
            sb.append(RagConstant.CARD_REF_HEADER_FORMAT.formatted(i + 1, doc.nameZh(), doc.nameEn(), orientation))
                    .append(RagConstant.CARD_REF_META_FORMAT.formatted(doc.ragDocKey(), doc.astrology()))
                    .append(RagConstant.CARD_REF_KEYWORDS_FORMAT.formatted(drawn.keywordsSnapshot()));

            appendSection(sb, doc, RagConstant.SECTION_IMAGERY);
            if (drawn.reversed()) {
                appendSection(sb, doc, RagConstant.SECTION_REVERSED);
                appendSection(sb, doc, RagConstant.SECTION_UPRIGHT);
            } else {
                appendSection(sb, doc, RagConstant.SECTION_UPRIGHT);
                appendSection(sb, doc, RagConstant.SECTION_REVERSED);
            }
            appendSection(sb, doc, RagConstant.SECTION_SCENARIOS);
            appendSection(sb, doc, RagConstant.SECTION_COMBINATIONS);
        }
        return sb.toString();
    }

    /**
     * 基于 AgentScope {@link SimpleKnowledge} 执行向量相似度检索。
     *
     * @param query 查询文本
     * @param limit 返回条数上限
     * @return 按相关性降序排列的知识分片列表
     */
    public List<TarotKnowledgeChunkView> search(String query, int limit) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(RagConstant.ERROR_SEARCH_QUERY_BLANK.getValue());
        }
        int effectiveLimit = limit <= 0
                ? ragProperties.getRetrieveLimit()
                : Math.min(limit, ApiPathConstant.MAX_KNOWLEDGE_SEARCH_LIMIT);
        RetrieveConfig config = RetrieveConfig.builder()
                .limit(effectiveLimit)
                .scoreThreshold(ragProperties.getScoreThreshold())
                .build();
        List<Document> results = knowledge.retrieve(query.trim(), config).block();
        if (results == null || results.isEmpty()) {
            return List.of();
        }
        return results.stream()
                .map(this::toChunkView)
                .toList();
    }

    /**
     * 获取当前已加载的知识库统计指标与向量模型信息。
     *
     * @return 知识库统计视图
     */
    public TarotKnowledgeStatsView getStats() {
        KnowledgeSnapshot current = this.snapshot;
        return new TarotKnowledgeStatsView(
                current.docsByKey().size(),
                current.cardDocsCount(),
                current.guideDocsCount(),
                current.chunkCount(),
                embeddingModel.getModelName(),
                embeddingModel.getDimensions(),
                ragProperties.getStoreType()
        );
    }

    /**
     * 根据数据库牌实体优先按 {@code ragDocKey}（回退按 {@code code}）匹配知识文档。
     *
     * @param current 当前知识库快照
     * @param entity  塔罗牌数据库实体
     * @return 匹配到的解析文档或 {@code null}
     */
    private ParsedKnowledgeDoc findDocForCard(KnowledgeSnapshot current, TarotCardEntity entity) {
        if (entity.getRagDocKey() != null) {
            ParsedKnowledgeDoc byKey = current.docsByKey().get(entity.getRagDocKey().toLowerCase(Locale.ROOT));
            if (byKey != null) {
                return byKey;
            }
        }
        if (entity.getCode() != null) {
            return current.docsByCode().get(entity.getCode().toLowerCase(Locale.ROOT));
        }
        return null;
    }

    /**
     * 向参考文本缓冲追加指定标题的章节内容。
     *
     * @param sb           字符串缓冲
     * @param doc          知识文档
     * @param sectionTitle 目标章节标题
     */
    private void appendSection(StringBuilder sb, ParsedKnowledgeDoc doc, String sectionTitle) {
        String content = doc.sectionMap().get(sectionTitle);
        if (content != null && !content.isBlank()) {
            sb.append("- ").append(sectionTitle).append("：").append(content).append("\n");
        }
    }

    /**
     * 构建写入向量库的增强型语义分片文本（前置牌名、关键词、占星与章节头信息）。
     *
     * @param doc     所属知识文档
     * @param section 章节内容视图
     * @return 拼装后的分片索引文本
     */
    private String buildChunkText(ParsedKnowledgeDoc doc, TarotKnowledgeSectionView section) {
        if (RagConstant.CATEGORY_CARD.equals(doc.category())) {
            return String.format(RagConstant.CARD_CHUNK_INDEX_FORMAT,
                    doc.nameZh(), doc.nameEn(), doc.code(),
                    doc.uprightKeywords(), doc.reversedKeywords(),
                    doc.astrology(), section.title(), section.content());
        }
        return String.format(RagConstant.GUIDE_CHUNK_INDEX_FORMAT, doc.title(), section.title(), section.content());
    }

    /**
     * 将 AgentScope 检索命中的 {@link Document} 转换为对外分片视图。
     *
     * @param doc AgentScope 文档结果
     * @return 知识分片视图
     */
    private TarotKnowledgeChunkView toChunkView(Document doc) {
        DocumentMetadata meta = doc.getMetadata();
        String ragDocKey = doc.getPayloadValueAs(RagConstant.KEY_RAG_DOC_KEY, String.class);
        if (ragDocKey == null || ragDocKey.isBlank()) {
            ragDocKey = meta.getDocId();
        }
        String code = doc.getPayloadValueAs(RagConstant.KEY_CODE, String.class);
        String title = doc.getPayloadValueAs(RagConstant.KEY_TITLE, String.class);
        String section = doc.getPayloadValueAs(RagConstant.KEY_SECTION, String.class);
        String content = doc.getPayloadValueAs(RagConstant.KEY_CHUNK_CONTENT, String.class);
        if (content == null || content.isBlank()) {
            content = meta.getContentText();
        }
        double score = doc.getScore() == null ? 0.0 : doc.getScore();
        return new TarotKnowledgeChunkView(
                ragDocKey,
                code,
                title == null ? ragDocKey : title,
                section == null ? "" : section,
                score,
                content == null ? "" : content
        );
    }

    /**
     * 当使用 {@code pgvector} 存储后端重建索引时，清空历史向量分片防止重启或手动重建后产生重复分片。
     */
    private void clearPgVectorTableSafely() {
        DataSource dataSource = dataSourceProvider != null ? dataSourceProvider.getIfAvailable() : null;
        if (dataSource == null) {
            return;
        }
        String schema = ragProperties.getPgvectorSchema();
        String table = ragProperties.getPgvectorTable();
        if (schema == null || table == null
                || !SAFE_SQL_IDENTIFIER.matcher(schema).matches()
                || !SAFE_SQL_IDENTIFIER.matcher(table).matches()) {
            return;
        }
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM " + schema + "." + table);
        } catch (Exception ex) {
            log.debug("清理 pgvector 历史分片跳过（可能表尚未创建）: {}", ex.getMessage());
        }
    }

    /**
     * 扫描并解析类路径下的全部 Markdown 知识库文件。
     *
     * @return 按资源 URI 排序后的解析文档列表
     */
    private List<ParsedKnowledgeDoc> loadAllDocuments() {
        try {
            Resource[] resources = resourcePatternResolver.getResources(RagConstant.KNOWLEDGE_RESOURCE_PATTERN);
            Arrays.sort(resources, Comparator.comparing(this::resourceSortKey));
            List<ParsedKnowledgeDoc> docs = new ArrayList<>(resources.length);
            for (Resource resource : resources) {
                if (!resource.exists() || !resource.isReadable()) {
                    continue;
                }
                String raw = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                docs.add(parseMarkdown(raw, resourceSortKey(resource)));
            }
            return docs;
        } catch (IOException ex) {
            throw new IllegalStateException(RagConstant.ERROR_LOAD_KNOWLEDGE_FAILED.getValue(), ex);
        }
    }

    /**
     * 提取用于确定性排序的资源定位符。
     *
     * @param resource Spring 资源句柄
     * @return 资源 URL 或文件名
     */
    private String resourceSortKey(Resource resource) {
        try {
            return resource.getURL().toString();
        } catch (IOException ex) {
            String filename = resource.getFilename();
            return filename == null ? "" : filename;
        }
    }

    /**
     * 解析单个 Markdown 知识文档的 YAML Frontmatter 元数据与二级章节结构。
     *
     * @param rawContent 原始 Markdown UTF-8 文本
     * @param sourceName 来源资源描述名（用于异常定位）
     * @return 解析完成的内部文档对象
     */
    private ParsedKnowledgeDoc parseMarkdown(String rawContent, String sourceName) {
        String normalized = rawContent.replace("\r\n", "\n").strip();
        if (!normalized.startsWith(RagConstant.YAML_START)) {
            throw new IllegalStateException(RagConstant.ERROR_MISSING_FRONTMATTER.getValue().formatted(sourceName));
        }
        int endIdx = normalized.indexOf(RagConstant.YAML_END, 4);
        int bodyStart;
        if (endIdx >= 0) {
            bodyStart = endIdx + 5;
        } else if (normalized.endsWith(RagConstant.YAML_END_EOF)) {
            endIdx = normalized.length() - 4;
            bodyStart = normalized.length();
        } else {
            throw new IllegalStateException(RagConstant.ERROR_UNCLOSED_FRONTMATTER.getValue().formatted(sourceName));
        }

        Map<String, String> meta = new LinkedHashMap<>();
        String frontmatter = normalized.substring(4, endIdx);
        for (String line : frontmatter.split("\n")) {
            int colonIdx = line.indexOf(':');
            if (colonIdx > 0) {
                String k = line.substring(0, colonIdx).trim();
                String v = line.substring(colonIdx + 1).trim();
                meta.put(k, v);
            }
        }

        String ragDocKey = meta.get(RagConstant.KEY_RAG_DOC_KEY);
        if (ragDocKey == null || ragDocKey.isBlank()) {
            throw new IllegalStateException(RagConstant.ERROR_MISSING_RAG_DOC_KEY.getValue().formatted(sourceName));
        }

        List<TarotKnowledgeSectionView> sections = new ArrayList<>();
        Map<String, String> sectionMap = new LinkedHashMap<>();
        String body = normalized.substring(bodyStart).strip();
        if (!body.isBlank()) {
            String currentTitle = null;
            StringBuilder currentBody = new StringBuilder();
            for (String line : body.split("\n")) {
                if (line.startsWith(RagConstant.MD_H2_PREFIX)) {
                    flushSection(currentTitle, currentBody, sections, sectionMap);
                    currentTitle = line.substring(3).trim();
                    currentBody.setLength(0);
                } else if (currentTitle != null) {
                    if (currentBody.length() > 0) {
                        currentBody.append("\n");
                    }
                    currentBody.append(line);
                }
            }
            flushSection(currentTitle, currentBody, sections, sectionMap);
        }

        String code = meta.get(RagConstant.KEY_CODE);
        boolean isGuide = RagConstant.CATEGORY_GUIDE.equalsIgnoreCase(meta.get(RagConstant.KEY_CATEGORY))
                || code == null || code.isBlank();
        String nameZh = meta.get(RagConstant.KEY_NAME_ZH);
        String nameEn = meta.get(RagConstant.KEY_NAME_EN);
        String title = isGuide
                ? meta.getOrDefault(RagConstant.KEY_TITLE, ragDocKey)
                : nameZh + " (" + nameEn + ")";
        Integer cardNumber = parseOptionalInt(meta.get(RagConstant.KEY_CARD_NUMBER));

        return new ParsedKnowledgeDoc(
                ragDocKey,
                isGuide ? null : code,
                cardNumber,
                nameZh,
                nameEn,
                meta.get(RagConstant.KEY_ARCANA_TYPE),
                meta.get(RagConstant.KEY_SUIT),
                meta.get(RagConstant.KEY_ELEMENT),
                meta.get(RagConstant.KEY_ASTROLOGY),
                meta.get(RagConstant.KEY_UPRIGHT_KEYWORDS),
                meta.get(RagConstant.KEY_REVERSED_KEYWORDS),
                title,
                isGuide ? RagConstant.CATEGORY_GUIDE : RagConstant.CATEGORY_CARD,
                List.copyOf(sections),
                Map.copyOf(sectionMap)
        );
    }

    /**
     * 提交并保存一个已读取完毕的二级标题章节。
     *
     * @param title      章节标题
     * @param body       章节正文缓冲
     * @param sections   有序章节列表
     * @param sectionMap 章节标题到正文映射
     */
    private void flushSection(
            String title,
            StringBuilder body,
            List<TarotKnowledgeSectionView> sections,
            Map<String, String> sectionMap
    ) {
        if (title == null || title.isBlank()) {
            return;
        }
        String text = body.toString().strip();
        if (!text.isEmpty()) {
            sections.add(new TarotKnowledgeSectionView(title, text));
            sectionMap.put(title, text);
        }
    }

    /**
     * 解析可选的整数元数据字段。
     *
     * @param raw 字符串数值
     * @return 整数或 {@code null}
     */
    private Integer parseOptionalInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return Integer.parseInt(raw.trim());
    }

    /**
     * 知识库不可变内存索引快照。
     *
     * @param docsByKey      按 {@code rag_doc_key} 小写索引的文档映射
     * @param docsByCode     按 {@code code} 小写索引的卡牌文档映射
     * @param cardDocsCount  卡牌文档数量
     * @param guideDocsCount 指南文档数量
     * @param chunkCount     总切片数量
     */
    private record KnowledgeSnapshot(
            Map<String, ParsedKnowledgeDoc> docsByKey,
            Map<String, ParsedKnowledgeDoc> docsByCode,
            int cardDocsCount,
            int guideDocsCount,
            int chunkCount
    ) {
    }

    /**
     * 单个解析完毕的知识库 Markdown 文档。
     *
     * @param ragDocKey        RAG 映射键
     * @param code             牌编码（指南文档为空）
     * @param cardNumber       牌号（指南文档为空）
     * @param nameZh           中文名称
     * @param nameEn           英文名称
     * @param arcanaType       阿卡纳类型
     * @param suit             花色
     * @param element          元素
     * @param astrology        占星对应
     * @param uprightKeywords  正位关键词
     * @param reversedKeywords 逆位关键词
     * @param title            文档展示标题
     * @param category         文档分类（CARD / GUIDE）
     * @param sections         有序章节列表
     * @param sectionMap       章节标题映射
     */
    private record ParsedKnowledgeDoc(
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
            String title,
            String category,
            List<TarotKnowledgeSectionView> sections,
            Map<String, String> sectionMap
    ) {
        /**
         * 转换为对外展示的知识文档详情视图。
         *
         * @return 知识文档详情视图
         */
        TarotKnowledgeDocView toDocView() {
            return new TarotKnowledgeDocView(
                    ragDocKey,
                    code,
                    cardNumber,
                    nameZh,
                    nameEn,
                    arcanaType,
                    suit,
                    element,
                    astrology,
                    uprightKeywords,
                    reversedKeywords,
                    sections
            );
        }
    }
}
