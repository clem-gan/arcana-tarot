package com.gyp.tarot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gyp.tarot.enums.AntiCrawlerConstant;
import com.gyp.tarot.enums.BlacklistTargetType;

import java.time.LocalDateTime;

/**
 * IP 与设备安全黑名单实体，对应 {@code security_blacklist} 表。
 */
@TableName(AntiCrawlerConstant.TABLE_SECURITY_BLACKLIST)
public class SecurityBlacklistEntity {

    /**
     * 黑名单记录主键 ID。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 封禁目标类型（IP / DEVICE）。
     */
    private BlacklistTargetType targetType;

    /**
     * 封禁目标值（标准化的 IP 或设备标识）。
     */
    private String targetValue;

    /**
     * 封禁原因描述。
     */
    private String reason;

    /**
     * 黑名单来源（ADMIN / AUTO_CRAWLER）。
     */
    private String source;

    /**
     * 操作管理员用户 ID（系统自动封禁时为空）。
     */
    private Long operatorId;

    /**
     * 当前是否生效。
     */
    private Boolean active;

    /**
     * 封禁过期时间（为空表示永久封禁）。
     */
    private LocalDateTime expiresAt;

    /**
     * 累计拦截命中次数。
     */
    private Long hitCount;

    /**
     * 最近一次命中拦截时间。
     */
    private LocalDateTime lastHitAt;

    /**
     * 记录创建时间。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 记录最近更新时间。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /**
     * 获取黑名单主键 ID。
     *
     * @return 主键 ID
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置黑名单主键 ID。
     *
     * @param id 主键 ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * 获取封禁目标类型。
     *
     * @return 目标类型
     */
    public BlacklistTargetType getTargetType() {
        return targetType;
    }

    /**
     * 设置封禁目标类型。
     *
     * @param targetType 目标类型
     */
    public void setTargetType(BlacklistTargetType targetType) {
        this.targetType = targetType;
    }

    /**
     * 获取封禁目标值。
     *
     * @return 目标值
     */
    public String getTargetValue() {
        return targetValue;
    }

    /**
     * 设置封禁目标值。
     *
     * @param targetValue 目标值
     */
    public void setTargetValue(String targetValue) {
        this.targetValue = targetValue;
    }

    /**
     * 获取封禁原因。
     *
     * @return 封禁原因
     */
    public String getReason() {
        return reason;
    }

    /**
     * 设置封禁原因。
     *
     * @param reason 封禁原因
     */
    public void setReason(String reason) {
        this.reason = reason;
    }

    /**
     * 获取封禁来源标识。
     *
     * @return 来源标识
     */
    public String getSource() {
        return source;
    }

    /**
     * 设置封禁来源标识。
     *
     * @param source 来源标识
     */
    public void setSource(String source) {
        this.source = source;
    }

    /**
     * 获取操作管理员 ID。
     *
     * @return 管理员 ID
     */
    public Long getOperatorId() {
        return operatorId;
    }

    /**
     * 设置操作管理员 ID。
     *
     * @param operatorId 管理员 ID
     */
    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    /**
     * 获取是否生效标志。
     *
     * @return 是否生效
     */
    public Boolean getActive() {
        return active;
    }

    /**
     * 设置是否生效标志。
     *
     * @param active 是否生效
     */
    public void setActive(Boolean active) {
        this.active = active;
    }

    /**
     * 获取封禁到期时间。
     *
     * @return 到期时间（空表示永久）
     */
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    /**
     * 设置封禁到期时间。
     *
     * @param expiresAt 到期时间
     */
    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    /**
     * 获取累计命中拦截次数。
     *
     * @return 拦截次数
     */
    public Long getHitCount() {
        return hitCount;
    }

    /**
     * 设置累计命中拦截次数。
     *
     * @param hitCount 拦截次数
     */
    public void setHitCount(Long hitCount) {
        this.hitCount = hitCount;
    }

    /**
     * 获取最近一次命中拦截时间。
     *
     * @return 最近命中时间
     */
    public LocalDateTime getLastHitAt() {
        return lastHitAt;
    }

    /**
     * 设置最近一次命中拦截时间。
     *
     * @param lastHitAt 最近命中时间
     */
    public void setLastHitAt(LocalDateTime lastHitAt) {
        this.lastHitAt = lastHitAt;
    }

    /**
     * 获取创建时间。
     *
     * @return 创建时间
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * 设置创建时间。
     *
     * @param createdAt 创建时间
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * 获取更新时间。
     *
     * @return 更新时间
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * 设置更新时间。
     *
     * @param updatedAt 更新时间
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
