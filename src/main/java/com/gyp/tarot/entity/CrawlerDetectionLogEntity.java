package com.gyp.tarot.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.gyp.tarot.enums.AntiCrawlerConstant;
import com.gyp.tarot.enums.CrawlerAction;

import java.time.LocalDateTime;

/**
 * 爬虫检测与黑名单拦截审计日志实体，对应 {@code crawler_detection_logs} 表。
 */
@TableName(AntiCrawlerConstant.TABLE_CRAWLER_DETECTION_LOGS)
public class CrawlerDetectionLogEntity {

    /**
     * 检测日志主键 ID。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 请求来源 IP 地址。
     */
    private String ipAddress;

    /**
     * 请求主设备标识。
     */
    private String deviceId;

    /**
     * HTTP 请求方法。
     */
    private String method;

    /**
     * 请求路径。
     */
    private String path;

    /**
     * 客户端 User-Agent 请求头快照。
     */
    private String userAgent;

    /**
     * 风险评分（0-100）。
     */
    private Integer riskScore;

    /**
     * 拦截判定原因。
     */
    private String reason;

    /**
     * 处置动作类型。
     */
    private CrawlerAction action;

    /**
     * 记录创建时间。
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 获取主键 ID。
     *
     * @return 主键 ID
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置主键 ID。
     *
     * @param id 主键 ID
     */
    public void setId(Long id) {
        this.id = id;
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
     * 获取设备标识。
     *
     * @return 设备标识
     */
    public String getDeviceId() {
        return deviceId;
    }

    /**
     * 设置设备标识。
     *
     * @param deviceId 设备标识
     */
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    /**
     * 获取请求方法。
     *
     * @return HTTP 请求方法
     */
    public String getMethod() {
        return method;
    }

    /**
     * 设置请求方法。
     *
     * @param method HTTP 请求方法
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
     * 获取风险评分。
     *
     * @return 风险评分
     */
    public Integer getRiskScore() {
        return riskScore;
    }

    /**
     * 设置风险评分。
     *
     * @param riskScore 风险评分
     */
    public void setRiskScore(Integer riskScore) {
        this.riskScore = riskScore;
    }

    /**
     * 获取判定原因。
     *
     * @return 原因说明
     */
    public String getReason() {
        return reason;
    }

    /**
     * 设置判定原因。
     *
     * @param reason 原因说明
     */
    public void setReason(String reason) {
        this.reason = reason;
    }

    /**
     * 获取处置动作。
     *
     * @return 处置动作枚举
     */
    public CrawlerAction getAction() {
        return action;
    }

    /**
     * 设置处置动作。
     *
     * @param action 处置动作枚举
     */
    public void setAction(CrawlerAction action) {
        this.action = action;
    }

    /**
     * 获取创建时间。
     *
     * @return 创建时间
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * 设置创建时间。
     *
     * @param createdAt 创建时间
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
