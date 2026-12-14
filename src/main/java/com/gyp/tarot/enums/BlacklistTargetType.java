package com.gyp.tarot.enums;

/**
 * 安全黑名单封禁目标类型枚举，支持按来源 IP 或客户端设备标识拉黑。
 */
public enum BlacklistTargetType {

    /**
     * 按客户端 IP 地址封禁。
     */
    IP,

    /**
     * 按设备标识（{@code X-Device-Id} / {@code X-Visitor-Id} / 服务端设备指纹）封禁。
     */
    DEVICE
}
