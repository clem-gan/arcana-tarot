package com.gyp.tarot.model;

import java.time.LocalDateTime;

/**
 * 网站访问流水明细视图。
 *
 * @param id         日志主键 ID
 * @param visitorId  匿名访客标识
 * @param ipAddress  客户端 IP 地址
 * @param userId     关联用户 ID（访客为空）
 * @param username   关联用户名或「访客」
 * @param method     HTTP 请求方法
 * @param path       请求路径
 * @param statusCode HTTP 响应状态码
 * @param userAgent  客户端 User-Agent
 * @param referer    请求来源 Referer
 * @param durationMs 请求耗时（毫秒）
 * @param createdAt  访问时间
 */
public record SiteAccessLogView(
        Long id,
        String visitorId,
        String ipAddress,
        Long userId,
        String username,
        String method,
        String path,
        int statusCode,
        String userAgent,
        String referer,
        long durationMs,
        LocalDateTime createdAt
) {
}
