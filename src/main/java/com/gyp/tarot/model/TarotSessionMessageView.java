package com.gyp.tarot.model;

import com.gyp.tarot.enums.MessageRole;

import java.time.LocalDateTime;

/**
 * 会话详情中的单条对话消息展示模型。
 *
 * @param role      消息角色（USER / ASSISTANT / SYSTEM）
 * @param content   消息正文
 * @param roundNo   对话轮次
 * @param createdAt 创建时间
 */
public record TarotSessionMessageView(
        MessageRole role,
        String content,
        int roundNo,
        LocalDateTime createdAt
) {
}
