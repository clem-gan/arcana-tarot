package com.gyp.tarot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.MessageRole;

import java.time.LocalDateTime;

/**
 * 占卜会话消息记录实体类，对应数据库 {@code tarot_session_messages} 表，用于前端历史消息分页展示。
 */
@TableName(AiGuardConstant.TABLE_TAROT_SESSION_MESSAGES)
public class TarotSessionMessageEntity {

    /**
     * 消息主键 ID。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联占卜会话内部 ID。
     */
    private Long tarotSessionId;

    /**
     * 消息发言角色（用户 / AI 助手 / 系统）。
     */
    private MessageRole role;

    /**
     * 消息正文内容。
     */
    private String content;

    /**
     * 对话轮次号（首轮占卜为 1）。
     */
    private Integer roundNo;

    /**
     * 创建时间。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 获取消息主键 ID。
     *
     * @return 主键 ID
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置消息主键 ID。
     *
     * @param id 主键 ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * 获取关联会话内部 ID。
     *
     * @return 会话内部 ID
     */
    public Long getTarotSessionId() {
        return tarotSessionId;
    }

    /**
     * 设置关联会话内部 ID。
     *
     * @param tarotSessionId 会话内部 ID
     */
    public void setTarotSessionId(Long tarotSessionId) {
        this.tarotSessionId = tarotSessionId;
    }

    /**
     * 获取发言角色。
     *
     * @return 发言角色
     */
    public MessageRole getRole() {
        return role;
    }

    /**
     * 设置发言角色。
     *
     * @param role 发言角色
     */
    public void setRole(MessageRole role) {
        this.role = role;
    }

    /**
     * 获取消息正文。
     *
     * @return 消息正文
     */
    public String getContent() {
        return content;
    }

    /**
     * 设置消息正文。
     *
     * @param content 消息正文
     */
    public void setContent(String content) {
        this.content = content;
    }

    /**
     * 获取对话轮次号。
     *
     * @return 对话轮次号
     */
    public Integer getRoundNo() {
        return roundNo;
    }

    /**
     * 设置对话轮次号。
     *
     * @param roundNo 对话轮次号
     */
    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }

    /**
     * 获取消息创建时间。
     *
     * @return 创建时间
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * 设置消息创建时间。
     *
     * @param createdAt 创建时间
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
