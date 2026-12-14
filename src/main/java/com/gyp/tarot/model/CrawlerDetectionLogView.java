package com.gyp.tarot.model;

import com.gyp.tarot.enums.CrawlerAction;

import java.time.LocalDateTime;

/**
 * 爬虫检测与拦截审计日志视图。
 *
 * @param id        日志 ID
 * @param ipAddress 来源 IP 地址
 * @param deviceId  设备标识
 * @param method    HTTP 方法
 * @param path      请求路径
 * @param userAgent 客户端 User-Agent
 * @param riskScore 风险评分
 * @param reason    拦截判定原因
 * @param action    处置动作
 * @param createdAt 拦截时间
 */
public record CrawlerDetectionLogView(
        Long id,
        String ipAddress,
        String deviceId,
        String method,
        String path,
        String userAgent,
        int riskScore,
        String reason,
        CrawlerAction action,
        LocalDateTime createdAt
) {
}
