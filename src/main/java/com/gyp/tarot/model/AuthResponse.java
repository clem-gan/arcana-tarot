package com.gyp.tarot.model;

/**
 * 登录或注册成功后的认证响应结果。
 *
 * @param token            Redis 存储的 Bearer 访问令牌
 * @param tokenType        令牌类型（固定 {@code Bearer}）
 * @param expiresInSeconds 令牌有效期（秒）
 * @param user             当前用户信息
 */
public record AuthResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        UserProfileView user
) {
}
