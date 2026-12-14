package com.gyp.tarot.enums;

/**
 * 邮箱验证码业务用途枚举。
 */
public enum EmailCodePurpose {
    /**
     * 注册新账号验证。
     */
    REGISTER("注册"),
    /**
     * 邮箱验证码登录。
     */
    LOGIN("登录");

    /**
     * 用于邮件主题与正文展示的中文用途名称。
     */
    private final String displayName;

    /**
     * 构造邮箱验证码用途枚举项。
     *
     * @param displayName 中文用途名称
     */
    EmailCodePurpose(String displayName) {
        this.displayName = displayName;
    }

    /**
     * 获取用于邮件主题与正文展示的中文用途名称。
     *
     * @return 中文用途名称
     */
    public String getDisplayName() {
        return displayName;
    }
}
