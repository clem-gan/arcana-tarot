package com.gyp.tarot.rag;

import com.gyp.tarot.enums.RagConstant;
import io.agentscope.core.embedding.EmbeddingModel;
import io.agentscope.core.message.ContentBlock;
import io.agentscope.core.message.TextBlock;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 零外部依赖的本地中英文混合特征哈希（Feature Hashing）向量嵌入模型。
 * <p>
 * 对中文字符提取一元/二元/三元切片并结合英文词元做带符号哈希与 L2 归一化，
 * 使 AgentScope {@code SimpleKnowledge} 在无外部 Embedding API Key 时亦可开箱完成检索。
 */
public class LocalHashEmbeddingModel implements EmbeddingModel {

    /**
     * 英文词元特征前缀。
     */
    private static final String PREFIX_WORD = "w:";

    /**
     * 中文一元字特征前缀。
     */
    private static final String PREFIX_CJK_1 = "c1:";

    /**
     * 中文二元词片特征前缀。
     */
    private static final String PREFIX_CJK_2 = "c2:";

    /**
     * 中文三元词片特征前缀。
     */
    private static final String PREFIX_CJK_3 = "c3:";

    /**
     * 输出向量的目标维度。
     */
    private final int dimensions;

    /**
     * 构造指定维度的本地特征哈希向量嵌入模型。
     *
     * @param dimensions 向量维度（必须为正整数）
     */
    public LocalHashEmbeddingModel(int dimensions) {
        if (dimensions <= 0) {
            throw new IllegalArgumentException(RagConstant.ERROR_DIMENSION_POSITIVE.getValue());
        }
        this.dimensions = dimensions;
    }

    /**
     * 将输入文本内容块异步映射为固定维度 L2 归一化特征向量。
     *
     * @param block AgentScope 内容块
     * @return 包含双精度向量数组的 {@link Mono}
     */
    @Override
    public Mono<double[]> embed(ContentBlock block) {
        String text = extractText(block);
        return Mono.just(embedText(text));
    }

    /**
     * 获取当前嵌入模型名称标识。
     *
     * @return 模型名称字符串
     */
    @Override
    public String getModelName() {
        return RagConstant.LOCAL_HASH_MODEL_PREFIX + dimensions;
    }

    /**
     * 获取当前嵌入向量维度。
     *
     * @return 向量维度
     */
    @Override
    public int getDimensions() {
        return dimensions;
    }

    /**
     * 对原始中英文文本执行分词切片、FNV-1a 双哈希映射及 L2 归一化。
     *
     * @param rawText 原始文本
     * @return L2 归一化特征向量
     */
    private double[] embedText(String rawText) {
        double[] vec = new double[dimensions];
        if (rawText == null || rawText.isBlank()) {
            return vec;
        }
        String text = rawText.toLowerCase(Locale.ROOT);
        Map<String, Double> weights = new HashMap<>();

        StringBuilder asciiWord = new StringBuilder();
        StringBuilder cjkRun = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (isCjk(ch)) {
                flushAsciiWord(asciiWord, weights);
                cjkRun.append(ch);
            } else if (Character.isLetterOrDigit(ch) || ch == '_' || ch == '-') {
                flushCjkRun(cjkRun, weights);
                asciiWord.append(ch);
            } else {
                flushAsciiWord(asciiWord, weights);
                flushCjkRun(cjkRun, weights);
            }
        }
        flushAsciiWord(asciiWord, weights);
        flushCjkRun(cjkRun, weights);

        for (Map.Entry<String, Double> entry : weights.entrySet()) {
            long h1 = fnv1a64(entry.getKey(), 0xcbf29ce484222325L);
            long h2 = fnv1a64(entry.getKey(), 0x9e3779b97f4a7c15L);
            int idx = (int) (Math.floorMod(h1, dimensions));
            double sign = (h2 & 1L) == 0L ? 1.0 : -1.0;
            double tfWeight = 1.0 + Math.log(entry.getValue());
            vec[idx] += sign * tfWeight;
        }

        double normSq = 0.0;
        for (double v : vec) {
            normSq += v * v;
        }
        if (normSq > 0.0) {
            double norm = Math.sqrt(normSq);
            for (int i = 0; i < vec.length; i++) {
                vec[i] /= norm;
            }
        }
        return vec;
    }

    /**
     * 刷新累积的英文词元缓冲并写入特征权重表。
     *
     * @param sb      英文词元缓冲区
     * @param weights 特征权重映射
     */
    private void flushAsciiWord(StringBuilder sb, Map<String, Double> weights) {
        if (sb.length() >= 2) {
            weights.merge(PREFIX_WORD + sb, 1.5, Double::sum);
        }
        sb.setLength(0);
    }

    /**
     * 刷新连续中文片段并生成一元、二元及三元特征权重。
     *
     * @param sb      连续中文字符缓冲区
     * @param weights 特征权重映射
     */
    private void flushCjkRun(StringBuilder sb, Map<String, Double> weights) {
        int len = sb.length();
        if (len == 0) {
            return;
        }
        for (int i = 0; i < len; i++) {
            weights.merge(PREFIX_CJK_1 + sb.charAt(i), 0.5, Double::sum);
            if (i + 1 < len) {
                weights.merge(PREFIX_CJK_2 + sb.substring(i, i + 2), 1.5, Double::sum);
            }
            if (i + 2 < len) {
                weights.merge(PREFIX_CJK_3 + sb.substring(i, i + 3), 1.8, Double::sum);
            }
        }
        sb.setLength(0);
    }

    /**
     * 判断字符是否属于中日韩统一表意文字区块。
     *
     * @param ch 待检测字符
     * @return {@code true} 表示为汉字
     */
    private boolean isCjk(char ch) {
        Character.UnicodeBlock block = Character.UnicodeBlock.of(ch);
        return block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
                || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A
                || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B
                || block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS;
    }

    /**
     * 计算 64 位 FNV-1a 哈希值。
     *
     * @param text 特征键
     * @param seed 初始哈希种子
     * @return 64 位哈希值
     */
    private long fnv1a64(String text, long seed) {
        long hash = seed;
        for (int i = 0; i < text.length(); i++) {
            hash ^= text.charAt(i);
            hash *= 0x100000001b3L;
        }
        return hash;
    }

    /**
     * 从 AgentScope {@link ContentBlock} 提取纯文本。
     *
     * @param block 内容块对象
     * @return 文本内容
     */
    private String extractText(ContentBlock block) {
        if (block instanceof TextBlock tb) {
            return tb.getText();
        }
        return block != null ? block.toString() : "";
    }
}
