package com.gyp.tarot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gyp.tarot.entity.SiteAccessLogEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 网站访问日志 Mapper，提供流水持久化及面向后台仪表盘的 SQL 聚合查询。
 */
@Mapper
public interface SiteAccessLogMapper extends BaseMapper<SiteAccessLogEntity> {

    /**
     * 统计全站累计独立访客数（UV）。
     *
     * @return 去重访客总数
     */
    @Select("SELECT COUNT(DISTINCT visitor_id) FROM site_access_logs")
    long countDistinctVisitors();

    /**
     * 统计指定起始时间之后的页面访问总数（PV）。
     *
     * @param start 统计起始时间
     * @return 访问总次数
     */
    @Select("SELECT COUNT(*) FROM site_access_logs WHERE created_at >= #{start}")
    long countPvSince(@Param("start") LocalDateTime start);

    /**
     * 统计指定起始时间之后的独立访客数（UV）。
     *
     * @param start 统计起始时间
     * @return 去重访客数
     */
    @Select("SELECT COUNT(DISTINCT visitor_id) FROM site_access_logs WHERE created_at >= #{start}")
    long countDistinctVisitorsSince(@Param("start") LocalDateTime start);

    /**
     * 按天聚合指定起始时间之后的 PV 与 UV 趋势数据。
     *
     * @param start 统计起始时间
     * @return 含 {@code stat_date}、{@code pv}、{@code uv} 字段的每日统计列表
     */
    @Select("SELECT CAST(created_at AS DATE) AS stat_date, COUNT(*) AS pv, "
            + "COUNT(DISTINCT visitor_id) AS uv "
            + "FROM site_access_logs WHERE created_at >= #{start} "
            + "GROUP BY CAST(created_at AS DATE) ORDER BY stat_date ASC")
    List<Map<String, Object>> selectDailyAccessStats(@Param("start") LocalDateTime start);

    /**
     * 聚合查询访问次数排名前 N 的接口或页面路径。
     *
     * @param limit 返回上限
     * @return 含 {@code path} 与 {@code cnt} 字段的排行榜列表
     */
    @Select("SELECT path, COUNT(*) AS cnt FROM site_access_logs "
            + "GROUP BY path ORDER BY cnt DESC, path ASC LIMIT #{limit}")
    List<Map<String, Object>> selectTopPaths(@Param("limit") int limit);
}
