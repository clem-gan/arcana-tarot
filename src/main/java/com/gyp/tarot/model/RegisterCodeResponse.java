package com.gyp.tarot.model;

/**
 * 发送注册验证码响应结果。
 *
 * @param target           目标标识
 * @param expiresInSeconds 验证码有效期（秒）
 * @param devCode          开发环境调试验证码（生产环境关闭 {@code tarot.auth.expose-dev-code} 时为 {@code null}）
 */
public record RegisterCodeResponse(
        String target,
        long expiresInSeconds,
        String devCode
) {
}
