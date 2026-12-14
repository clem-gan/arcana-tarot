package com.gyp.tarot.model;

/**
 * 热门访问路径统计项视图。
 *
 * @param path  接口或页面路径
 * @param count 累计访问次数
 */
public record PathCountView(
        String path,
        long count
) {
}
