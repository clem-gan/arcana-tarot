package com.gyp.tarot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gyp.tarot.enums.AiGuardConstant;

import java.time.LocalDateTime;

/**
 * 占卜会话抽牌明细实体类，对应数据库 {@code tarot_session_cards} 表。
 */
@TableName(AiGuardConstant.TABLE_TAROT_SESSION_CARDS)
public class TarotSessionCardEntity {

    /**
     * 抽牌明细主键 ID。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联占卜会话内部 ID。
     */
    private Long tarotSessionId;

    /**
     * 关联塔罗牌主键 ID。
     */
    private Long cardId;

    /**
     * 抽牌顺序/牌位序号（从 1 开始）。
     */
    private Integer positionIndex;

    /**
     * 牌位名称快照。
     */
    private String positionName;

    /**
     * 牌位含义快照。
     */
    private String positionMeaning;

    /**
     * 是否为逆位。
     */
    private Boolean reversed;

    /**
     * 抽牌瞬间对应的正逆位关键词快照。
     */
    private String keywordsSnapshot;

    /**
     * 抽牌时间。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime drawnAt;

    /**
     * 获取明细主键 ID。
     *
     * @return 主键 ID
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置明细主键 ID。
     *
     * @param id 主键 ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * 获取会话内部 ID。
     *
     * @return 会话内部 ID
     */
    public Long getTarotSessionId() {
        return tarotSessionId;
    }

    /**
     * 设置会话内部 ID。
     *
     * @param tarotSessionId 会话内部 ID
     */
    public void setTarotSessionId(Long tarotSessionId) {
        this.tarotSessionId = tarotSessionId;
    }

    /**
     * 获取塔罗牌 ID。
     *
     * @return 塔罗牌 ID
     */
    public Long getCardId() {
        return cardId;
    }

    /**
     * 设置塔罗牌 ID。
     *
     * @param cardId 塔罗牌 ID
     */
    public void setCardId(Long cardId) {
        this.cardId = cardId;
    }

    /**
     * 获取牌位序号。
     *
     * @return 牌位序号
     */
    public Integer getPositionIndex() {
        return positionIndex;
    }

    /**
     * 设置牌位序号。
     *
     * @param positionIndex 牌位序号
     */
    public void setPositionIndex(Integer positionIndex) {
        this.positionIndex = positionIndex;
    }

    /**
     * 获取牌位名称。
     *
     * @return 牌位名称
     */
    public String getPositionName() {
        return positionName;
    }

    /**
     * 设置牌位名称。
     *
     * @param positionName 牌位名称
     */
    public void setPositionName(String positionName) {
        this.positionName = positionName;
    }

    /**
     * 获取牌位含义。
     *
     * @return 牌位含义
     */
    public String getPositionMeaning() {
        return positionMeaning;
    }

    /**
     * 设置牌位含义。
     *
     * @param positionMeaning 牌位含义
     */
    public void setPositionMeaning(String positionMeaning) {
        this.positionMeaning = positionMeaning;
    }

    /**
     * 获取是否逆位标识。
     *
     * @return {@code true} 表示逆位
     */
    public Boolean getReversed() {
        return reversed;
    }

    /**
     * 设置是否逆位标识。
     *
     * @param reversed {@code true} 表示逆位
     */
    public void setReversed(Boolean reversed) {
        this.reversed = reversed;
    }

    /**
     * 获取关键词快照。
     *
     * @return 关键词文本
     */
    public String getKeywordsSnapshot() {
        return keywordsSnapshot;
    }

    /**
     * 设置关键词快照。
     *
     * @param keywordsSnapshot 关键词文本
     */
    public void setKeywordsSnapshot(String keywordsSnapshot) {
        this.keywordsSnapshot = keywordsSnapshot;
    }

    /**
     * 获取抽牌时间。
     *
     * @return 抽牌时间
     */
    public LocalDateTime getDrawnAt() {
        return drawnAt;
    }

    /**
     * 设置抽牌时间。
     *
     * @param drawnAt 抽牌时间
     */
    public void setDrawnAt(LocalDateTime drawnAt) {
        this.drawnAt = drawnAt;
    }
}
