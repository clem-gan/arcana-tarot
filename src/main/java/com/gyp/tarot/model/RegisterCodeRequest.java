package com.gyp.tarot.model;

/**
 * 发送注册验证码请求参数。
 *
 * @param target 接收验证码的用户名或邮箱标识
 */
public record RegisterCodeRequest(String target) {
}
