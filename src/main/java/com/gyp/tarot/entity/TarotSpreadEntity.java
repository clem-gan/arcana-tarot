package com.gyp.tarot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.DeckScope;
import com.gyp.tarot.enums.SpreadCategory;

import java.time.LocalDateTime;

/**
 * 塔罗牌阵定义实体类，对应数据库 {@code tarot_spreads} 表。
 */
@TableName(AiGuardConstant.TABLE_TAROT_SPREADS)
public class TarotSpreadEntity {

    /**
     * 牌阵主键 ID。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 牌阵唯一编码。
     */
    private String code;

    /**
     * 牌阵中文名称。
     */
    private String name;

    /**
     * 牌阵适用场景描述。
     */
    private String description;

    /**
     * 牌阵主题分类。
     */
    private SpreadCategory category;

    /**
     * 牌阵固定抽牌张数。
     */
    private Integer cardCount;

    /**
     * 抽牌范围（全套 78 张或仅大阿卡纳）。
     */
    private DeckScope deckScope;

    /**
     * 前端展示排序序号。
     */
    private Integer sortOrder;

    /**
     * 是否启用该牌阵。
     */
    private Boolean enabled;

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
     * 获取牌阵主键 ID。
     *
     * @return 主键 ID
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置牌阵主键 ID。
     *
     * @param id 主键 ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * 获取牌阵编码。
     *
     * @return 牌阵编码
     */
    public String getCode() {
        return code;
    }

    /**
     * 设置牌阵编码。
     *
     * @param code 牌阵编码
     */
    public void setCode(String code) {
        this.code = code;
    }

    /**
     * 获取牌阵名称。
     *
     * @return 牌阵名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置牌阵名称。
     *
     * @param name 牌阵名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取牌阵描述。
     *
     * @return 牌阵描述
     */
    public String getDescription() {
        return description;
    }

    /**
     * 设置牌阵描述。
     *
     * @param description 牌阵描述
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * 获取牌阵分类。
     *
     * @return 牌阵分类
     */
    public SpreadCategory getCategory() {
        return category;
    }

    /**
     * 设置牌阵分类。
     *
     * @param category 牌阵分类
     */
    public void setCategory(SpreadCategory category) {
        this.category = category;
    }

    /**
     * 获取抽牌张数。
     *
     * @return 抽牌张数
     */
    public Integer getCardCount() {
        return cardCount;
    }

    /**
     * 设置抽牌张数。
     *
     * @param cardCount 抽牌张数
     */
    public void setCardCount(Integer cardCount) {
        this.cardCount = cardCount;
    }

    /**
     * 获取抽牌范围。
     *
     * @return 抽牌范围
     */
    public DeckScope getDeckScope() {
        return deckScope;
    }

    /**
     * 设置抽牌范围。
     *
     * @param deckScope 抽牌范围
     */
    public void setDeckScope(DeckScope deckScope) {
        this.deckScope = deckScope;
    }

    /**
     * 获取排序值。
     *
     * @return 排序值
     */
    public Integer getSortOrder() {
        return sortOrder;
    }

    /**
     * 设置排序值。
     *
     * @param sortOrder 排序值
     */
    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    /**
     * 获取是否启用标识。
     *
     * @return 是否启用
     */
    public Boolean getEnabled() {
        return enabled;
    }

    /**
     * 设置是否启用标识。
     *
     * @param enabled 是否启用
     */
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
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
