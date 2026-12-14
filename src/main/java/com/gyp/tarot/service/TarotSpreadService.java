package com.gyp.tarot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gyp.tarot.entity.TarotSpreadEntity;
import com.gyp.tarot.entity.TarotSpreadPositionEntity;
import com.gyp.tarot.enums.AgentConstant;
import com.gyp.tarot.mapper.TarotSpreadMapper;
import com.gyp.tarot.mapper.TarotSpreadPositionMapper;
import com.gyp.tarot.model.TarotSpreadPositionView;
import com.gyp.tarot.model.TarotSpreadView;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 塔罗牌阵查询服务，负责从数据库加载启用的牌阵及其有序牌位定义。
 */
@Service
public class TarotSpreadService {

    /**
     * 牌阵主表 Mapper。
     */
    private final TarotSpreadMapper spreadMapper;

    /**
     * 牌位明细表 Mapper。
     */
    private final TarotSpreadPositionMapper positionMapper;

    /**
     * 通过构造器注入牌阵与牌位 Mapper。
     *
     * @param spreadMapper   牌阵主表 Mapper
     * @param positionMapper 牌位明细表 Mapper
     */
    public TarotSpreadService(TarotSpreadMapper spreadMapper, TarotSpreadPositionMapper positionMapper) {
        this.spreadMapper = spreadMapper;
        this.positionMapper = positionMapper;
    }

    /**
     * 查询所有已启用的塔罗牌阵及其牌位定义（批量加载牌位以避免 N+1 查询）。
     *
     * @return 按 {@code sortOrder} 升序排列的牌阵视图列表
     */
    public List<TarotSpreadView> listEnabledSpreads() {
        List<TarotSpreadEntity> spreads = spreadMapper.selectList(
                new LambdaQueryWrapper<TarotSpreadEntity>()
                        .eq(TarotSpreadEntity::getEnabled, true)
                        .orderByAsc(TarotSpreadEntity::getSortOrder)
                        .orderByAsc(TarotSpreadEntity::getId)
        );
        if (spreads.isEmpty()) {
            return List.of();
        }

        List<Long> spreadIds = spreads.stream().map(TarotSpreadEntity::getId).toList();
        Map<Long, List<TarotSpreadPositionView>> positionsBySpreadId = positionMapper.selectList(
                        new LambdaQueryWrapper<TarotSpreadPositionEntity>()
                                .in(TarotSpreadPositionEntity::getSpreadId, spreadIds)
                                .orderByAsc(TarotSpreadPositionEntity::getPositionIndex)
                ).stream()
                .collect(Collectors.groupingBy(
                        TarotSpreadPositionEntity::getSpreadId,
                        Collectors.mapping(this::toPositionView, Collectors.toList())
                ));

        return spreads.stream()
                .map(spread -> toSpreadView(
                        spread,
                        positionsBySpreadId.getOrDefault(spread.getId(), Collections.emptyList())
                ))
                .toList();
    }

    /**
     * 根据牌阵编码查询启用的牌阵详情及其有序牌位定义。
     *
     * @param code 牌阵唯一编码（如 {@code three_card_time}）
     * @return 牌阵详情视图
     * @throws IllegalArgumentException 当编码为空或未找到启用牌阵时抛出
     */
    public TarotSpreadView getSpreadByCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SPREAD_NOT_FOUND.getValue().formatted(code));
        }
        TarotSpreadEntity spread = spreadMapper.selectOne(
                new LambdaQueryWrapper<TarotSpreadEntity>()
                        .eq(TarotSpreadEntity::getCode, code.trim())
                        .eq(TarotSpreadEntity::getEnabled, true)
        );
        if (spread == null) {
            throw new IllegalArgumentException(AgentConstant.ERROR_SPREAD_NOT_FOUND.getValue().formatted(code));
        }
        List<TarotSpreadPositionView> positions = positionMapper.selectList(
                        new LambdaQueryWrapper<TarotSpreadPositionEntity>()
                                .eq(TarotSpreadPositionEntity::getSpreadId, spread.getId())
                                .orderByAsc(TarotSpreadPositionEntity::getPositionIndex)
                ).stream()
                .map(this::toPositionView)
                .toList();
        return toSpreadView(spread, positions);
    }

    /**
     * 将牌位数据库实体转换为对外展示视图。
     *
     * @param entity 牌位实体
     * @return 牌位视图对象
     */
    private TarotSpreadPositionView toPositionView(TarotSpreadPositionEntity entity) {
        return new TarotSpreadPositionView(
                entity.getPositionIndex(),
                entity.getPositionName(),
                entity.getPositionMeaning()
        );
    }

    /**
     * 将牌阵实体及其牌位视图集合组装为完整牌阵视图。
     *
     * @param spread    牌阵实体
     * @param positions 有序牌位列表
     * @return 牌阵详情视图
     */
    private TarotSpreadView toSpreadView(TarotSpreadEntity spread, List<TarotSpreadPositionView> positions) {
        return new TarotSpreadView(
                spread.getCode(),
                spread.getName(),
                spread.getDescription(),
                spread.getCategory(),
                spread.getCardCount(),
                spread.getDeckScope(),
                positions
        );
    }
}
