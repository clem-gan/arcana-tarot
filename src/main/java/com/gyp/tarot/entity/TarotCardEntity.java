package com.gyp.tarot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.ArcanaType;
import com.gyp.tarot.enums.TarotElement;
import com.gyp.tarot.enums.TarotSuit;
import com.gyp.tarot.model.TarotCard;

import java.time.LocalDateTime;

/**
 * 塔罗牌基础元数据实体类，对应数据库 {@code tarot_cards} 表。
 * <p>
 * 关系库仅存储结构化元数据（编号、名称、关键词、RAG 文档映射键等），深度解析文本由 RAG 知识库承接。
 */
@TableName(AiGuardConstant.TABLE_TAROT_CARDS)
public class TarotCardEntity {

    /**
     * 塔罗牌主键 ID。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 牌面唯一编码（如 {@code major_00_fool}）。
     */
    private String code;

    /**
     * 全套 78 张牌顺序编号（0-77）。
     */
    private Integer cardNumber;

    /**
     * 阿卡纳分类（大阿卡纳 / 小阿卡纳）。
     */
    private ArcanaType arcanaType;

    /**
     * 花色（大阿卡纳为 NONE，小阿卡纳为四元素花色）。
     */
    private TarotSuit suit;

    /**
     * 所属牌组内部排序序号。
     */
    private Integer suitRank;

    /**
     * 塔罗牌中文名称。
     */
    private String nameZh;

    /**
     * 塔罗牌英文名称。
     */
    private String nameEn;

    /**
     * 所属四大元素属性。
     */
    private TarotElement element;

    /**
     * 正位核心关键词。
     */
    private String uprightKeywords;

    /**
     * 逆位核心关键词。
     */
    private String reversedKeywords;

    /**
     * 牌面图片路径（前端优先使用 JS+CSS 构造牌面）。
     */
    private String imageUrl;

    /**
     * 关联 RAG 知识库文档键。
     */
    private String ragDocKey;

    /**
     * 是否启用该牌。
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
     * 按指定正/逆位状态转换为对外展示的 {@link TarotCard} 视图记录。
     *
     * @param reversed {@code true} 表示逆位，{@code false} 表示正位
     * @return 包含对应正/逆位关键词与编码的塔罗牌对象
     */
    public TarotCard toCard(boolean reversed) {
        return new TarotCard(
                cardNumber,
                nameZh,
                nameEn,
                reversed,
                reversed ? reversedKeywords : uprightKeywords,
                code
        );
    }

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
     * 获取牌面唯一编码。
     *
     * @return 牌面编码
     */
    public String getCode() {
        return code;
    }

    /**
     * 设置牌面唯一编码。
     *
     * @param code 牌面编码
     */
    public void setCode(String code) {
        this.code = code;
    }

    /**
     * 获取牌号（0-77）。
     *
     * @return 牌号
     */
    public Integer getCardNumber() {
        return cardNumber;
    }

    /**
     * 设置牌号（0-77）。
     *
     * @param cardNumber 牌号
     */
    public void setCardNumber(Integer cardNumber) {
        this.cardNumber = cardNumber;
    }

    /**
     * 获取阿卡纳类型。
     *
     * @return 阿卡纳类型
     */
    public ArcanaType getArcanaType() {
        return arcanaType;
    }

    /**
     * 设置阿卡纳类型。
     *
     * @param arcanaType 阿卡纳类型
     */
    public void setArcanaType(ArcanaType arcanaType) {
        this.arcanaType = arcanaType;
    }

    /**
     * 获取牌面花色。
     *
     * @return 牌面花色
     */
    public TarotSuit getSuit() {
        return suit;
    }

    /**
     * 设置牌面花色。
     *
     * @param suit 牌面花色
     */
    public void setSuit(TarotSuit suit) {
        this.suit = suit;
    }

    /**
     * 获取花色组内序号。
     *
     * @return 组内序号
     */
    public Integer getSuitRank() {
        return suitRank;
    }

    /**
     * 设置花色组内序号。
     *
     * @param suitRank 组内序号
     */
    public void setSuitRank(Integer suitRank) {
        this.suitRank = suitRank;
    }

    /**
     * 获取中文名称。
     *
     * @return 中文名称
     */
    public String getNameZh() {
        return nameZh;
    }

    /**
     * 设置中文名称。
     *
     * @param nameZh 中文名称
     */
    public void setNameZh(String nameZh) {
        this.nameZh = nameZh;
    }

    /**
     * 获取英文名称。
     *
     * @return 英文名称
     */
    public String getNameEn() {
        return nameEn;
    }

    /**
     * 设置英文名称。
     *
     * @param nameEn 英文名称
     */
    public void setNameEn(String nameEn) {
        this.nameEn = nameEn;
    }

    /**
     * 获取所属元素。
     *
     * @return 四元素枚举
     */
    public TarotElement getElement() {
        return element;
    }

    /**
     * 设置所属元素。
     *
     * @param element 四元素枚举
     */
    public void setElement(TarotElement element) {
        this.element = element;
    }

    /**
     * 获取正位关键词。
     *
     * @return 正位关键词
     */
    public String getUprightKeywords() {
        return uprightKeywords;
    }

    /**
     * 设置正位关键词。
     *
     * @param uprightKeywords 正位关键词
     */
    public void setUprightKeywords(String uprightKeywords) {
        this.uprightKeywords = uprightKeywords;
    }

    /**
     * 获取逆位关键词。
     *
     * @return 逆位关键词
     */
    public String getReversedKeywords() {
        return reversedKeywords;
    }

    /**
     * 设置逆位关键词。
     *
     * @param reversedKeywords 逆位关键词
     */
    public void setReversedKeywords(String reversedKeywords) {
        this.reversedKeywords = reversedKeywords;
    }

    /**
     * 获取图片资源路径。
     *
     * @return 图片 URL
     */
    public String getImageUrl() {
        return imageUrl;
    }

    /**
     * 设置图片资源路径。
     *
     * @param imageUrl 图片 URL
     */
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    /**
     * 获取 RAG 文档映射键。
     *
     * @return RAG 文档键
     */
    public String getRagDocKey() {
        return ragDocKey;
    }

    /**
     * 设置 RAG 文档映射键。
     *
     * @param ragDocKey RAG 文档键
     */
    public void setRagDocKey(String ragDocKey) {
        this.ragDocKey = ragDocKey;
    }

    /**
     * 获取是否启用状态。
     *
     * @return 是否启用
     */
    public Boolean getEnabled() {
        return enabled;
    }

    /**
     * 设置是否启用状态。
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
