package com.gyp.tarot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gyp.tarot.entity.TarotCardEntity;
import com.gyp.tarot.enums.AgentConstant;
import com.gyp.tarot.enums.ArcanaType;
import com.gyp.tarot.enums.DeckScope;
import com.gyp.tarot.mapper.TarotCardMapper;
import com.gyp.tarot.model.TarotCard;
import com.gyp.tarot.model.TarotCardDetailView;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 塔罗牌库与抽牌服务，基于数据库 {@code tarot_cards} 表提供全套 78 张及仅大阿卡纳抽牌能力。
 */
@Service
public class TarotDeckService {

    /**
     * 单次抽牌的内部结果，保留数据库实体引用（含主键）与随机正逆位状态。
     *
     * @param entity   塔罗牌数据库实体
     * @param reversed {@code true} 表示逆位，{@code false} 表示正位
     */
    public record DrawnCard(TarotCardEntity entity, boolean reversed) {
        /**
         * 转换为对外展示的 {@link TarotCard} 视图。
         *
         * @return 塔罗牌视图对象
         */
        public TarotCard toCard() {
            return entity.toCard(reversed);
        }

        /**
         * 获取当前正/逆位对应的关键词快照。
         *
         * @return 正位或逆位关键词文本
         */
        public String keywordsSnapshot() {
            return reversed ? entity.getReversedKeywords() : entity.getUprightKeywords();
        }
    }

    /**
     * 安全随机数生成器，用于洗牌以及随机决定每张牌的正逆位。
     */
    private final Random random = new SecureRandom();

    /**
     * 塔罗牌元数据 Mapper。
     */
    private final TarotCardMapper tarotCardMapper;

    /**
     * 通过构造器注入塔罗牌 Mapper。
     *
     * @param tarotCardMapper 塔罗牌元数据 Mapper
     */
    public TarotDeckService(TarotCardMapper tarotCardMapper) {
        this.tarotCardMapper = tarotCardMapper;
    }

    /**
     * 获取全部启用的大阿卡纳牌正位预览列表（22 张）。
     *
     * @return 包含全部大阿卡纳正位牌的不可变列表
     */
    public List<TarotCard> getAllMajorArcana() {
        return queryEnabledEntities(ArcanaType.MAJOR).stream()
                .map(entity -> entity.toCard(false))
                .toList();
    }

    /**
     * 获取全部启用的 78 张塔罗牌完整元数据列表，支持按阿卡纳类型筛选。
     *
     * @param arcanaType 可选的阿卡纳类型过滤条件，为 {@code null} 时返回全套启用牌库
     * @return 按牌号升序排列的塔罗牌元数据详情列表
     */
    public List<TarotCardDetailView> getAllCards(ArcanaType arcanaType) {
        return queryEnabledEntities(arcanaType).stream()
                .map(this::toDetailView)
                .toList();
    }

    /**
     * 获取全部启用的 78 张塔罗牌完整元数据列表。
     *
     * @return 按牌号升序排列的完整塔罗牌元数据详情列表
     */
    public List<TarotCardDetailView> getAllCards() {
        return getAllCards(null);
    }

    /**
     * 默认从完整 78 张启用牌库中无放回随机抽取指定数量的牌，并随机分配正/逆位。
     *
     * @param count 需要抽取的牌数（1 到 78 之间）
     * @return 抽取到的不重复塔罗牌列表
     * @throws IllegalArgumentException 当抽牌数量超出可用牌库范围时抛出
     */
    public List<TarotCard> drawCards(int count) {
        return drawCards(count, DeckScope.FULL_78);
    }

    /**
     * 按指定牌库范围无放回随机抽取指定数量的塔罗牌，并随机分配正/逆位。
     *
     * @param count 需要抽取的牌数
     * @param scope 抽牌范围（仅大阿卡纳或全套 78 张），为空时默认 {@link DeckScope#FULL_78}
     * @return 抽取到的不重复塔罗牌列表
     * @throws IllegalArgumentException 当抽牌数量超出所选牌库范围时抛出
     */
    public List<TarotCard> drawCards(int count, DeckScope scope) {
        return drawCardEntities(count, scope).stream()
                .map(DrawnCard::toCard)
                .toList();
    }

    /**
     * 按指定牌库范围无放回随机抽取指定数量的牌实体及正逆位状态，供需要入库外键的占卜会话服务调用。
     *
     * @param count 需要抽取的牌数
     * @param scope 抽牌范围，为空时默认 {@link DeckScope#FULL_78}
     * @return 包含牌实体与正逆位标记的列表
     * @throws IllegalArgumentException 当抽牌数量超出所选牌库范围时抛出
     */
    public List<DrawnCard> drawCardEntities(int count, DeckScope scope) {
        DeckScope resolvedScope = scope == null ? DeckScope.FULL_78 : scope;
        ArcanaType filter = resolvedScope == DeckScope.MAJOR_ONLY ? ArcanaType.MAJOR : null;
        List<TarotCardEntity> pool = new ArrayList<>(queryEnabledEntities(filter));
        int maxCount = pool.size();
        if (count < AgentConstant.MIN_CARD_COUNT || count > maxCount) {
            throw new IllegalArgumentException(
                    AgentConstant.ERROR_DRAW_COUNT_OUT_OF_RANGE.getValue()
                            .formatted(AgentConstant.MIN_CARD_COUNT, maxCount)
            );
        }
        Collections.shuffle(pool, random);
        return pool.subList(0, count).stream()
                .map(entity -> new DrawnCard(entity, random.nextBoolean()))
                .toList();
    }

    /**
     * 查询数据库中的启用塔罗牌实体列表。
     *
     * @param arcanaType 可选阿卡纳分类过滤
     * @return 按牌号升序排列的牌实体列表
     */
    private List<TarotCardEntity> queryEnabledEntities(ArcanaType arcanaType) {
        LambdaQueryWrapper<TarotCardEntity> wrapper = new LambdaQueryWrapper<TarotCardEntity>()
                .eq(TarotCardEntity::getEnabled, true)
                .eq(arcanaType != null, TarotCardEntity::getArcanaType, arcanaType)
                .orderByAsc(TarotCardEntity::getCardNumber);
        return tarotCardMapper.selectList(wrapper);
    }

    /**
     * 将塔罗牌实体转换为对外详情视图。
     *
     * @param entity 塔罗牌数据库实体
     * @return 塔罗牌元数据详情视图
     */
    private TarotCardDetailView toDetailView(TarotCardEntity entity) {
        return new TarotCardDetailView(
                entity.getCardNumber(),
                entity.getCode(),
                entity.getArcanaType(),
                entity.getSuit(),
                entity.getSuitRank(),
                entity.getNameZh(),
                entity.getNameEn(),
                entity.getElement(),
                entity.getUprightKeywords(),
                entity.getReversedKeywords(),
                entity.getImageUrl(),
                entity.getRagDocKey()
        );
    }
}
