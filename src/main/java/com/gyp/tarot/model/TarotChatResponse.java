package com.gyp.tarot.model;

/**
 * 塔罗占卜多轮追问响应模型。
 *
 * @param sessionId 会话唯一标识
 * @param roundNo   本次追问所属轮次
 * @param message   用户本轮追问文本
 * @param reply     AI 占卜师的回答正文
 */
public record TarotChatResponse(
        String sessionId,
        int roundNo,
        String message,
        String reply
) {
}
