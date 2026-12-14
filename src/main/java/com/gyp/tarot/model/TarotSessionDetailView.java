package com.gyp.tarot.model;

import com.gyp.tarot.enums.SessionStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 占卜会话完整详情展示模型，聚合问题、牌阵、抽牌结果与历史对话。
 *
 * @param sessionId  会话唯一标识
 * @param question   初始占卜问题
 * @param spreadCode 牌阵编码（自定义牌阵时可能为 {@code null}）
 * @param spreadName 牌阵名称
 * @param status     会话状态
 * @param createdAt  会话创建时间
 * @param cards      有序抽牌列表
 * @param messages   有序对话历史列表
 */
public record TarotSessionDetailView(
        String sessionId,
        String question,
        String spreadCode,
        String spreadName,
        SessionStatus status,
        LocalDateTime createdAt,
        List<TarotSessionCardView> cards,
        List<TarotSessionMessageView> messages
) {
}
