package com.gyp.tarot.model;

import java.time.LocalDateTime;

/**
 * AI 接口调用及安全防护审计记录视图。
 *
 * @param id               日志主键 ID
 * @param userId           关联用户 ID
 * @param username         用户名快照
 * @param ipAddress        客户端 IP 地址
 * @param endpoint         调用接口路径
 * @param promptTokens     输入提示词估算 Token 数
 * @param completionTokens 模型回复估算 Token 数
 * @param totalTokens      总消耗 Token 数
 * @param durationMs       响应耗时（毫秒）
 * @param blocked          是否被安全防护拦截
 * @param blockReason      拦截原因说明
 * @param createdAt        调用时间
 */
public record AiUsageLogView(
        Long id,
        Long userId,
        String username,
        String ipAddress,
        String endpoint,
        int promptTokens,
        int completionTokens,
        int totalTokens,
        long durationMs,
        boolean blocked,
        String blockReason,
        LocalDateTime createdAt
) {
}
