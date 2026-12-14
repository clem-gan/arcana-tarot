package com.gyp.tarot.model;

import com.gyp.tarot.enums.BlacklistTargetType;

import java.time.LocalDateTime;

/**
 * 黑名单条目管理视图。
 *
 * @param id          黑名单记录 ID
 * @param targetType  封禁目标类型（IP / DEVICE）
 * @param targetValue 封禁目标值
 * @param reason      封禁原因
 * @param source      来源（ADMIN / AUTO_CRAWLER）
 * @param operatorId  操作管理员 ID
 * @param active      是否启用
 * @param expiresAt   到期时间（为空表示永久）
 * @param hitCount    累计拦截命中次数
 * @param lastHitAt   最近命中时间
 * @param createdAt   创建时间
 */
public record SecurityBlacklistView(
        Long id,
        BlacklistTargetType targetType,
        String targetValue,
        String reason,
        String source,
        Long operatorId,
        boolean active,
        LocalDateTime expiresAt,
        long hitCount,
        LocalDateTime lastHitAt,
        LocalDateTime createdAt
) {
}
