package com.gyp.tarot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gyp.tarot.entity.SecurityBlacklistEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * IP 与设备安全黑名单 MyBatis-Plus 数据访问 Mapper。
 */
@Mapper
public interface SecurityBlacklistMapper extends BaseMapper<SecurityBlacklistEntity> {
}
