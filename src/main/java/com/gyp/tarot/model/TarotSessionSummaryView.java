package com.gyp.tarot.model;

import com.gyp.tarot.enums.SessionStatus;

import java.time.LocalDateTime;

/**
 * 占卜会话列表摘要视图。
 *
 * @param sessionId  会话唯一标识
 * @param userId     归属用户 ID
 * @param username   归属用户名（访客时为空）
 * @param nickname   归属用户昵称
 * @param question   占卜问题
 * @param summary    AI 解牌回答摘要
 * @param spreadCode 牌阵编码
 * @param spreadName 牌阵名称
 * @param status     会话状态
 * @param createdAt  创建时间
 * @param updatedAt  最后更新时间
 */
public record TarotSessionSummaryView(
        String sessionId,
        Long userId,
        String username,
        String nickname,
        String question,
        String summary,
        String spreadCode,
        String spreadName,
        SessionStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    /**
     * 兼容旧八参构造器。
     */
    public TarotSessionSummaryView(
            String sessionId,
            Long userId,
            String question,
            String spreadCode,
            String spreadName,
            SessionStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this(sessionId, userId, null, null, question, null, spreadCode, spreadName, status, createdAt, updatedAt);
    }
}
