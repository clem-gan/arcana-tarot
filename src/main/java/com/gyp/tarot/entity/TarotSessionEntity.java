package com.gyp.tarot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.SessionStatus;

import java.time.LocalDateTime;

/**
 * 塔罗占卜会话主记录实体类，对应数据库 {@code tarot_sessions} 表。
 * <p>
 * 其中 {@code sessionId} 与 AgentScope {@code RuntimeContext.sessionId} 一一对应，串联业务记录与多轮对话记忆。
 */
@TableName(AiGuardConstant.TABLE_TAROT_SESSIONS)
public class TarotSessionEntity {

    /**
     * 会话主键 ID。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 会话外部唯一标识。
     */
    private String sessionId;

    /**
     * 所属用户 ID（可为空）。
     */
    private Long userId;

    /**
     * 关联牌阵 ID（可为空）。
     */
    private Long spreadId;

    /**
     * 提问者原始问题。
     */
    private String question;

    /**
     * AI 解牌回答摘要。
     */
    private String summary;

    /**
     * 会话当前状态。
     */
    private SessionStatus status;

    /**
     * 创建时间。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 最后更新时间。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /**
     * 获取会话主键 ID。
     *
     * @return 主键 ID
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置会话主键 ID。
     *
     * @param id 主键 ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * 获取外部会话 ID。
     *
     * @return 会话 ID
     */
    public String getSessionId() {
        return sessionId;
    }

    /**
     * 设置外部会话 ID。
     *
     * @param sessionId 会话 ID
     */
    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    /**
     * 获取归属用户 ID。
     *
     * @return 用户 ID
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * 设置归属用户 ID。
     *
     * @param userId 用户 ID
     */
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    /**
     * 获取关联牌阵 ID。
     *
     * @return 牌阵 ID
     */
    public Long getSpreadId() {
        return spreadId;
    }

    /**
     * 设置关联牌阵 ID。
     *
     * @param spreadId 牌阵 ID
     */
    public void setSpreadId(Long spreadId) {
        this.spreadId = spreadId;
    }

    /**
     * 获取占卜问题。
     *
     * @return 占卜问题
     */
    public String getQuestion() {
        return question;
    }

    /**
     * 设置占卜问题。
     *
     * @param question 占卜问题
     */
    public void setQuestion(String question) {
        this.question = question;
    }

    /**
     * 获取回答摘要。
     *
     * @return 回答摘要
     */
    public String getSummary() {
        return summary;
    }

    /**
     * 设置回答摘要。
     *
     * @param summary 回答摘要
     */
    public void setSummary(String summary) {
        this.summary = summary;
    }

    /**
     * 获取会话状态。
     *
     * @return 会话状态
     */
    public SessionStatus getStatus() {
        return status;
    }

    /**
     * 设置会话状态。
     *
     * @param status 会话状态
     */
    public void setStatus(SessionStatus status) {
        this.status = status;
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
     * 获取最后更新时间。
     *
     * @return 更新时间
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * 设置最后更新时间。
     *
     * @param updatedAt 更新时间
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
