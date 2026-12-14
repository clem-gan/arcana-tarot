package com.gyp.tarot.model;

import com.gyp.tarot.enums.EmailCodePurpose;

/**
 * 发送邮箱验证码请求参数。
 *
 * @param email   收件人邮箱地址
 * @param purpose 验证码用途（{@code REGISTER} 或 {@code LOGIN}，为空时默认 {@code REGISTER}）
 */
public record EmailCodeRequest(
        String email,
        EmailCodePurpose purpose
) {
}
