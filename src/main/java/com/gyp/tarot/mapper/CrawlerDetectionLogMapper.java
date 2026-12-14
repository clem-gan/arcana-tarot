package com.gyp.tarot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gyp.tarot.entity.CrawlerDetectionLogEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 爬虫检测与拦截审计日志 MyBatis-Plus 数据访问 Mapper。
 */
@Mapper
public interface CrawlerDetectionLogMapper extends BaseMapper<CrawlerDetectionLogEntity> {
}
