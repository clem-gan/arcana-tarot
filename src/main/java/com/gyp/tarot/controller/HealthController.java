package com.gyp.tarot.controller;

import com.gyp.tarot.enums.AgentConstant;
import com.gyp.tarot.enums.ApiPathConstant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 服务健康检查控制器，提供基础存活探针接口。
 */
@RestController
@RequestMapping(ApiPathConstant.API_HEALTH)
public class HealthController {

    /**
     * 构造健康检查控制器。
     */
    public HealthController() {
    }

    /**
     * 返回当前服务的运行状态与服务名称。
     *
     * @return 包含 {@code status} 和 {@code service} 字段的状态映射
     */
    @GetMapping
    public Map<String, Object> health() {
        return Map.of(
                AgentConstant.FIELD_STATUS, AgentConstant.HEALTH_STATUS_UP.getValue(),
                AgentConstant.FIELD_SERVICE, AgentConstant.SERVICE_NAME.getValue()
        );
    }
}
