package com.gyp.tarot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gyp.tarot.enums.AiGuardConstant;

import java.time.LocalDateTime;

/**
 * 网站访问审计日志实体，对应 {@code site_access_logs} 表。
 */
@TableName(AiGuardConstant.TABLE_SITE_ACCESS_LOGS)
public class SiteAccessLogEntity {

    /**
     * 访问日志主键 ID。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 访客唯一标识（前端访客 ID 或基于 IP/UA 哈希生成）。
     */
    private String visitorId;

    /**
     * 来源客户端 IP 地址。
     */
    private String ipAddress;

    /**
     * 关联已登录用户 ID（游客访问时为空）。
     */
    private Long userId;

    /**
     * HTTP 请求方法（GET / POST 等）。
     */
    private String method;

    /**
     * 请求 URI 路径。
     */
    private String path;

    /**
     * HTTP 响应状态码。
     */
    private Integer statusCode;

    /**
     * 客户端 User-Agent 标识。
     */
    private String userAgent;

    /**
     * 请求来源页面 Referer。
     */
    private String referer;

    /**
     * 请求处理耗时（毫秒）。
     */
    private Long durationMs;

    /**
     * 访问发生时间。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 获取日志主键 ID。
     *
     * @return 主键 ID
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置日志主键 ID。
     *
     * @param id 主键 ID
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * 获取访客唯一标识。
     *
     * @return 访客 ID
     */
    public String getVisitorId() {
        return visitorId;
    }

    /**
     * 设置访客唯一标识。
     *
     * @param visitorId 访客 ID
     */
    public void setVisitorId(String visitorId) {
        this.visitorId = visitorId;
    }

    /**
     * 获取来源 IP 地址。
     *
     * @return IP 地址
     */
    public String getIpAddress() {
        return ipAddress;
    }

    /**
     * 设置来源 IP 地址。
     *
     * @param ipAddress IP 地址
     */
    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    /**
     * 获取已登录用户 ID。
     *
     * @return 用户 ID
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * 设置已登录用户 ID。
     *
     * @param userId 用户 ID
     */
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    /**
     * 获取 HTTP 请求方法。
     *
     * @return HTTP 方法
     */
    public String getMethod() {
        return method;
    }

    /**
     * 设置 HTTP 请求方法。
     *
     * @param method HTTP 方法
     */
    public void setMethod(String method) {
        this.method = method;
    }

    /**
     * 获取请求路径。
     *
     * @return 请求路径
     */
    public String getPath() {
        return path;
    }

    /**
     * 设置请求路径。
     *
     * @param path 请求路径
     */
    public void setPath(String path) {
        this.path = path;
    }

    /**
     * 获取响应状态码。
     *
     * @return HTTP 状态码
     */
    public Integer getStatusCode() {
        return statusCode;
    }

    /**
     * 设置响应状态码。
     *
     * @param statusCode HTTP 状态码
     */
    public void setStatusCode(Integer statusCode) {
        this.statusCode = statusCode;
    }

    /**
     * 获取客户端 User-Agent。
     *
     * @return User-Agent 文本
     */
    public String getUserAgent() {
        return userAgent;
    }

    /**
     * 设置客户端 User-Agent。
     *
     * @param userAgent User-Agent 文本
     */
    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    /**
     * 获取请求来源页 Referer。
     *
     * @return Referer 地址
     */
    public String getReferer() {
        return referer;
    }

    /**
     * 设置请求来源页 Referer。
     *
     * @param referer Referer 地址
     */
    public void setReferer(String referer) {
        this.referer = referer;
    }

    /**
     * 获取请求耗时。
     *
     * @return 耗时（毫秒）
     */
    public Long getDurationMs() {
        return durationMs;
    }

    /**
     * 设置请求耗时。
     *
     * @param durationMs 耗时（毫秒）
     */
    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    /**
     * 获取访问时间。
     *
     * @return 访问时间
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * 设置访问时间。
     *
     * @param createdAt 访问时间
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
