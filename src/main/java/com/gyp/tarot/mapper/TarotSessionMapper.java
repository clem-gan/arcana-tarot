package com.gyp.tarot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gyp.tarot.entity.TarotSessionEntity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 占卜会话主记录表（{@code tarot_sessions}）MyBatis-Plus Mapper 接口。
 */
public interface TarotSessionMapper extends BaseMapper<TarotSessionEntity> {

    /**
     * 按天统计指定起始时间之后的新增占卜会话数。
     *
     * @param start 统计起始时间
     * @return 含 {@code stat_date} 与 {@code cnt} 字段的每日占卜数量列表
     */
    @Select("SELECT CAST(created_at AS DATE) AS stat_date, COUNT(*) AS cnt "
            + "FROM tarot_sessions WHERE created_at >= #{start} "
            + "GROUP BY CAST(created_at AS DATE) ORDER BY stat_date ASC")
    List<Map<String, Object>> selectDailyReadings(@Param("start") LocalDateTime start);

    /**
     * 按牌阵分组统计全站占卜会话分布情况（无预设牌阵归为 -1）。
     *
     * @return 含 {@code spread_id} 与 {@code cnt} 字段的分布列表
     */
    @Select("SELECT COALESCE(spread_id, -1) AS spread_id, COUNT(*) AS cnt "
            + "FROM tarot_sessions GROUP BY COALESCE(spread_id, -1) ORDER BY cnt DESC")
    List<Map<String, Object>> selectSpreadUsageStats();
}
