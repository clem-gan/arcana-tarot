package com.gyp.tarot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gyp.tarot.entity.AiUsageLogEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * AI 接口调用与防护日志 Mapper，提供流水落库与 Token 聚合查询。
 */
@Mapper
public interface AiUsageLogMapper extends BaseMapper<AiUsageLogEntity> {

    /**
     * 统计被凭据校验或频控策略拦截的 AI 请求总数。
     *
     * @return 被拦截请求总次数
     */
    @Select("SELECT COUNT(*) FROM ai_usage_logs WHERE blocked = TRUE")
    long countBlockedCalls();

    /**
     * 统计指定时间之后正常放行的 AI 调用次数。
     *
     * @param start 统计起始时间
     * @return 放行调用次数
     */
    @Select("SELECT COUNT(*) FROM ai_usage_logs WHERE blocked = FALSE AND created_at >= #{start}")
    long countAllowedCallsSince(@Param("start") LocalDateTime start);

    /**
     * 统计指定时间之后正常放行的 AI 累计消耗 Token 数。
     *
     * @param start 统计起始时间
     * @return 累计 Token 总量
     */
    @Select("SELECT COALESCE(SUM(total_tokens), 0) FROM ai_usage_logs WHERE blocked = FALSE AND created_at >= #{start}")
    long sumAllowedTokensSince(@Param("start") LocalDateTime start);

    /**
     * 按天聚合指定起始时间之后正常放行的 AI Token 消耗量。
     *
     * @param start 统计起始时间
     * @return 含 {@code stat_date} 与 {@code tokens} 字段的每日消耗列表
     */
    @Select("SELECT CAST(created_at AS DATE) AS stat_date, COALESCE(SUM(total_tokens), 0) AS tokens "
            + "FROM ai_usage_logs WHERE blocked = FALSE AND created_at >= #{start} "
            + "GROUP BY CAST(created_at AS DATE) ORDER BY stat_date ASC")
    List<Map<String, Object>> selectDailyAllowedTokens(@Param("start") LocalDateTime start);
}
