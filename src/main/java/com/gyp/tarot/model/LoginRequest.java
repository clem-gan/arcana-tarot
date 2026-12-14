package com.gyp.tarot.model;

/**
 * 用户登录请求参数。
 *
 * @param username 用户名或邮箱
 * @param password 明文密码
 */
public record LoginRequest(
        String username,
        String password
) {
}
