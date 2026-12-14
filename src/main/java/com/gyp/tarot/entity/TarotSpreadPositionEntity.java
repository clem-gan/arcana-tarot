package com.gyp.tarot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gyp.tarot.enums.AiGuardConstant;

/**
 * 塔罗牌阵牌位定义实体类，对应数据库 {@code tarot_spread_positions} 表。
 */
@TableName(AiGuardConstant.TABLE_TAROT_SPREAD_POSITIONS)
public class TarotSpreadPositionEntity {

    /**
     * 牌位主键 ID。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属牌阵 ID。
     */
    private Long spreadId;

    /**
     * 牌位序号（从 1 开始）。
     */
    private Integer positionIndex;

    /**
     * 牌位名称。
     */
    private String positionName;

    /**
     * 牌位占卜含义说明。
     */
    private String positionMeaning;

    /**
     * 获取牌位主键 ID。
     *
     * @return 主键 ID
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置牌位主键 ID。
     *
     * @param id 主键 ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * 获取所属牌阵 ID。
     *
     * @return 牌阵 ID
     */
    public Long getSpreadId() {
        return spreadId;
    }

    /**
     * 设置所属牌阵 ID。
     *
     * @param spreadId 牌阵 ID
     */
    public void setSpreadId(Long spreadId) {
        this.spreadId = spreadId;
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
     * 获取牌位含义说明。
     *
     * @return 牌位含义
     */
    public String getPositionMeaning() {
        return positionMeaning;
    }

    /**
     * 设置牌位含义说明。
     *
     * @param positionMeaning 牌位含义
     */
    public void setPositionMeaning(String positionMeaning) {
        this.positionMeaning = positionMeaning;
    }
}
