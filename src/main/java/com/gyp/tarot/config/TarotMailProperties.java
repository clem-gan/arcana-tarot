package com.gyp.tarot.config;

import com.gyp.tarot.enums.AuthConstant;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 邮箱验证码发送配置属性类，绑定 {@code tarot.mail.*}。
 */
@ConfigurationProperties(prefix = AuthConstant.CONFIG_PREFIX_MAIL)
public class TarotMailProperties {

    /**
     * 是否开启真实 SMTP 邮件投递。
     */
    private boolean enabled = true;

    /**
     * 发件人邮箱地址。
     */
    private String from = "";

    /**
     * 发件人显示名称。
     */
    private String fromName = AuthConstant.DEFAULT_MAIL_FROM_NAME;

    /**
     * 获取邮件投递总开关。
     *
     * @return {@code true} 表示启用真实投递
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 设置邮件投递总开关。
     *
     * @param enabled 是否启用真实投递
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 获取发件人邮箱地址。
     *
     * @return 发件人地址
     */
    public String getFrom() {
        return from;
    }

    /**
     * 设置发件人邮箱地址。
     *
     * @param from 发件人地址
     */
    public void setFrom(String from) {
        this.from = from;
    }

    /**
     * 获取发件人显示名称。
     *
     * @return 发件人名称
     */
    public String getFromName() {
        return fromName;
    }

    /**
     * 设置发件人显示名称。
     *
     * @param fromName 发件人名称
     */
    public void setFromName(String fromName) {
        this.fromName = fromName;
    }
}
