package com.gyp.tarot.rag;

import com.gyp.tarot.enums.RagConstant;
import io.agentscope.core.hook.Hook;
import io.agentscope.core.hook.HookEvent;
import io.agentscope.core.hook.PreReasoningEvent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.message.TextBlock;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;

/**
 * 大模型推理前置上下文压缩 Hook：在多轮追问时自动剥离首轮长篇 RAG 附注，
 * 并通过滑动窗口裁剪早期陈旧对话轮次，从而大幅削减重复输入 Token 并稳定提示词前缀缓存。
 */
public class TarotContextWindowHook implements Hook {

    /**
     * 滑动窗口保留的最近问答轮次上限。
     */
    private final int maxHistoryRounds;

    /**
     * 构造上下文窗口压缩 Hook。
     *
     * @param maxHistoryRounds 滑动窗口保留的最近对话轮数（最小为 1）
     */
    public TarotContextWindowHook(int maxHistoryRounds) {
        this.maxHistoryRounds = Math.max(maxHistoryRounds, 1);
    }

    /**
     * 拦截 {@link PreReasoningEvent}，在真正发送至大模型前压缩冗余历史上下文。
     *
     * @param event 智能体生命周期钩子事件
     * @param <T>   钩子事件泛型
     * @return 处理后的事件 Mono
     */
    @Override
    public <T extends HookEvent> Mono<T> onEvent(T event) {
        if (event instanceof PreReasoningEvent preReasoning) {
            preReasoning.setInputMessages(compactMessages(preReasoning.getInputMessages()));
        }
        return Mono.just(event);
    }

    /**
     * 压缩即将发送给大模型的消息列表：
     * 1. 保留 System 提示词稳定前缀；
     * 2. 进入多轮追问后移除首轮 USER 消息中的长篇 RAG 知识库参考段落（保留问题、牌阵与抽牌列表）；
     * 3. 当对话超出窗口阈值时，仅保留「首轮问答锚点 + 最近 N 轮对话」。
     *
     * @param rawMessages 原始待发送消息列表
     * @return 压缩后的不可变消息列表
     */
    public List<Msg> compactMessages(List<Msg> rawMessages) {
        if (rawMessages == null || rawMessages.isEmpty()) {
            return rawMessages;
        }
        List<Msg> systemMessages = new ArrayList<>();
        List<Msg> conversationMessages = new ArrayList<>();
        for (Msg msg : rawMessages) {
            if (msg == null) {
                continue;
            }
            if (msg.getRole() == MsgRole.SYSTEM) {
                systemMessages.add(msg);
            } else {
                conversationMessages.add(msg);
            }
        }
        if (conversationMessages.isEmpty()) {
            return List.copyOf(systemMessages);
        }

        // 进入多轮追问时剥离首轮 USER 提示词中的 RAG 参考段落，避免每轮追问重复发送首轮长文
        if (conversationMessages.size() > 1) {
            for (int i = 0; i < conversationMessages.size(); i++) {
                Msg msg = conversationMessages.get(i);
                if (msg.getRole() == MsgRole.USER) {
                    conversationMessages.set(i, stripRagAppendix(msg));
                    break;
                }
            }
        }

        // 滑动窗口保留：首轮问答锚点（前 2 条：首轮问题/牌面 + 首轮 AI 解读）+ 最近 maxHistoryRounds 轮对话
        int anchorCount = Math.min(2, conversationMessages.size());
        int tailCount = maxHistoryRounds * 2;
        List<Msg> compactedConversation;
        if (conversationMessages.size() > anchorCount + tailCount) {
            compactedConversation = new ArrayList<>(anchorCount + tailCount);
            compactedConversation.addAll(conversationMessages.subList(0, anchorCount));
            compactedConversation.addAll(
                    conversationMessages.subList(conversationMessages.size() - tailCount, conversationMessages.size())
            );
        } else {
            compactedConversation = conversationMessages;
        }

        List<Msg> merged = new ArrayList<>(systemMessages.size() + compactedConversation.size());
        merged.addAll(systemMessages);
        merged.addAll(compactedConversation);
        return List.copyOf(merged);
    }

    /**
     * 从首轮用户消息中剥离 {@link RagConstant#PROMPT_RAG_SECTION_HEADER} 及其后的冗长知识库参考文本。
     *
     * @param message 原始用户消息
     * @return 剥离后的消息副本（若不含 RAG 标记则原样返回）
     */
    private Msg stripRagAppendix(Msg message) {
        String text = message.getTextContent();
        if (text == null || text.isEmpty()) {
            return message;
        }
        String markerWithPadding = "\n\n" + RagConstant.PROMPT_RAG_SECTION_HEADER;
        int idx = text.indexOf(markerWithPadding);
        if (idx < 0) {
            idx = text.indexOf(RagConstant.PROMPT_RAG_SECTION_HEADER);
        }
        if (idx <= 0) {
            return message;
        }
        String compactText = text.substring(0, idx).stripTrailing();
        return message.withContent(List.of(TextBlock.builder().text(compactText).build()));
    }
}
