package com.gyp.tarot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 塔罗牌占卜应用启动类。
 */
@SpringBootApplication
public class TarotApplication {

    /**
     * 应用程序主入口，启动 Spring Boot 容器。
     *
     * @param args 命令行启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(TarotApplication.class, args);
    }
}
