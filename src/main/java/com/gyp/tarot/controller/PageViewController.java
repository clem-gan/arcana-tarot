package com.gyp.tarot.controller;

import com.gyp.tarot.enums.ApiPathConstant;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 后台管理控制台页面入口路由转发器。
 */
@Controller
public class PageViewController {

    /**
     * 构造页面视图路由转发器。
     */
    public PageViewController() {
    }

    /**
     * 将 {@code /admin} 转发至静态控制台页面 {@code /admin.html}。
     *
     * @return 静态控制台页面转发视图名
     */
    @GetMapping(ApiPathConstant.PAGE_ADMIN)
    public String adminConsole() {
        return ApiPathConstant.FORWARD_ADMIN_HTML;
    }
}
