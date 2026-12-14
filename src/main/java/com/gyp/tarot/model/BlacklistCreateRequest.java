package com.gyp.tarot.model;

import com.gyp.tarot.enums.BlacklistTargetType;

/**
 * 管理员手动新增 IP 或设备黑名单请求载体。
 *
 * @param targetType      封禁目标类型（IP / DEVICE）
 * @param targetValue     封禁目标 IP 地址或设备标识
 * @param reason          封禁原因说明
 * @param durationMinutes 封禁持续分钟数（为空或小于等于 0 表示永久封禁）
 */
public record BlacklistCreateRequest(
        BlacklistTargetType targetType,
        String targetValue,
        String reason,
        Long durationMinutes
) {
}
