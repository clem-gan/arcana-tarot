package com.gyp.tarot.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 持久层配置类，负责扫描 Mapper 接口并注册分页插件。
 */
@Configuration
@MapperScan("com.gyp.tarot.mapper")
public class MybatisPlusConfig {

    /**
     * 注册 MyBatis-Plus 拦截器链，启用自动识别数据库类型的分页插件（兼容 PostgreSQL 与 H2）。
     *
     * @return 配置完成的分页拦截器实例
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }
}
