package com.gyp.tarot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gyp.tarot.enums.AiGuardConstant;

import java.time.LocalDateTime;

/**
 * AI 接口调用与 Token 消耗防护日志实体，对应 {@code ai_usage_logs} 表。
 */
@TableName(AiGuardConstant.TABLE_AI_USAGE_LOGS)
public class AiUsageLogEntity {

    /**
     * 调用记录主键 ID。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 触发调用的用户 ID。
     */
    private Long userId;

    /**
     * 触发调用的用户名快照。
     */
    private String username;

    /**
     * 请求来源 IP 地址。
     */
    private String ipAddress;

    /**
     * 被调用的 AI 接口路径。
     */
    private String endpoint;

    /**
     * 估算的输入提示词 Token 数。
     */
    private Integer promptTokens;

    /**
     * 估算的模型输出 Token 数。
     */
    private Integer completionTokens;

    /**
     * 本次调用总 Token 消耗。
     */
    private Integer totalTokens;

    /**
     * 模型响应耗时（毫秒）。
     */
    private Long durationMs;

    /**
     * 是否被安全防护拦截。
     */
    private Boolean blocked;

    /**
     * 被拦截时的详细原因说明。
     */
    private String blockReason;

    /**
     * 记录创建时间。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 获取主键 ID。
     *
     * @return 主键 ID
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置主键 ID。
     *
     * @param id 主键 ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * 获取用户 ID。
     *
     * @return 用户 ID
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * 设置用户 ID。
     *
     * @param userId 用户 ID
     */
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    /**
     * 获取用户名快照。
     *
     * @return 用户名
     */
    public String getUsername() {
        return username;
    }

    /**
     * 设置用户名快照。
     *
     * @param username 用户名
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * 获取来源 IP 地址。
     *
     * @return IP 地址
     */
    public String getIpAddress() {
        return ipAddress;
    }

    /**
     * 设置来源 IP 地址。
     *
     * @param ipAddress IP 地址
     */
    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    /**
     * 获取调用接口路径。
     *
     * @return 接口路径
     */
    public String getEndpoint() {
        return endpoint;
    }

    /**
     * 设置调用接口路径。
     *
     * @param endpoint 接口路径
     */
    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    /**
     * 获取输入 Token 估算值。
     *
     * @return 输入 Token 数
     */
    public Integer getPromptTokens() {
        return promptTokens;
    }

    /**
     * 设置输入 Token 估算值。
     *
     * @param promptTokens 输入 Token 数
     */
    public void setPromptTokens(Integer promptTokens) {
        this.promptTokens = promptTokens;
    }

    /**
     * 获取输出 Token 估算值。
     *
     * @return 输出 Token 数
     */
    public Integer getCompletionTokens() {
        return completionTokens;
    }

    /**
     * 设置输出 Token 估算值。
     *
     * @param completionTokens 输出 Token 数
     */
    public void setCompletionTokens(Integer completionTokens) {
        this.completionTokens = completionTokens;
    }

    /**
     * 获取总 Token 消耗。
     *
     * @return 总 Token 数
     */
    public Integer getTotalTokens() {
        return totalTokens;
    }

    /**
     * 设置总 Token 消耗。
     *
     * @param totalTokens 总 Token 数
     */
    public void setTotalTokens(Integer totalTokens) {
        this.totalTokens = totalTokens;
    }

    /**
     * 获取调用耗时。
     *
     * @return 耗时（毫秒）
     */
    public Long getDurationMs() {
        return durationMs;
    }

    /**
     * 设置调用耗时。
     *
     * @param durationMs 耗时（毫秒）
     */
    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    /**
     * 获取是否被拦截标识。
     *
     * @return {@code true} 表示已被拦截
     */
    public Boolean getBlocked() {
        return blocked;
    }

    /**
     * 设置是否被拦截标识。
     *
     * @param blocked {@code true} 表示已被拦截
     */
    public void setBlocked(Boolean blocked) {
        this.blocked = blocked;
    }

    /**
     * 获取拦截原因。
     *
     * @return 拦截原因文本
     */
    public String getBlockReason() {
        return blockReason;
    }

    /**
     * 设置拦截原因。
     *
     * @param blockReason 拦截原因文本
     */
    public void setBlockReason(String blockReason) {
        this.blockReason = blockReason;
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
}
