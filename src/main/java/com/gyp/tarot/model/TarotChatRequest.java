package com.gyp.tarot.model;

/**
 * 塔罗占卜多轮追问请求模型。
 *
 * @param sessionId 目标占卜会话 ID（也可通过请求头 {@code X-Session-Id} 传入）
 * @param message   用户的追问内容（必填，不可为空白）
 * @param userId    可选的用户标识（也可通过请求头 {@code X-User-Id} 传入）
 */
public record TarotChatRequest(
        String sessionId,
        String message,
        String userId
) {
}
