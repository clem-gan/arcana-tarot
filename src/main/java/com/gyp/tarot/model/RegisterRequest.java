package com.gyp.tarot.model;

/**
 * 用户注册请求参数。
 *
 * @param username   登录用户名（3-32 位字母、数字、下划线或短横线）
 * @param password   登录密码（6-64 位）
 * @param email      可选邮箱地址
 * @param nickname   可选昵称
 * @param verifyCode 可选注册验证码（当 {@code tarot.auth.require-register-code=true} 时必填）
 */
public record RegisterRequest(
        String username,
        String password,
        String email,
        String nickname,
        String verifyCode
) {
}
