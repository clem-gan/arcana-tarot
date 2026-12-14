package com.gyp.tarot.model;

/**
 * 邮箱验证码登录请求参数。
 *
 * @param email 注册邮箱地址
 * @param code  6 位数字邮箱验证码
 */
public record EmailLoginRequest(
        String email,
        String code
) {
}
