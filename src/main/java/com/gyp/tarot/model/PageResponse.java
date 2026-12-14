package com.gyp.tarot.model;

import java.util.List;

/**
 * 通用分页响应模型。
 *
 * @param page    当前页码（从 1 开始）
 * @param size    每页条数
 * @param total   总记录数
 * @param records 当前页数据列表
 * @param <T>     记录条目类型
 */
public record PageResponse<T>(
        long page,
        long size,
        long total,
        List<T> records
) {
}
