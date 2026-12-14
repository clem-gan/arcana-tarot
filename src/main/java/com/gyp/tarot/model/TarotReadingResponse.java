package com.gyp.tarot.model;

import java.util.List;

/**
 * 塔罗占卜响应结果模型。
 *
 * @param sessionId      本次占卜关联的会话标识（可用于后续追问与历史查询）
 * @param question       经过规整的提问者问题
 * @param spreadType     本次占卜使用的牌阵名称或编码
 * @param cards          本次抽取到的塔罗牌列表（包含正逆位与关键词）
 * @param interpretation AI 生成的塔罗牌面解读与建议正文
 */
public record TarotReadingResponse(
        String sessionId,       // 本次占卜关联的会话 ID
        String question,        // 提问者的占卜问题
        String spreadType,      // 本次使用的牌阵类型
        List<TarotCard> cards,  // 抽取到的塔罗牌列表
        String interpretation   // AI 生成的解读内容
) {
}
