package com.apex.motors.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.*;
import org.springframework.web.servlet.config.annotation.*;
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AccountInterceptor accounts;
    public WebConfig(AccountInterceptor accounts) { this.accounts = accounts; }
    @Bean
    static MybatisPlusInterceptor pagination() {
        var plugin = new MybatisPlusInterceptor();
        plugin.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return plugin;
    }
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**").addResourceLocations(
            java.nio.file.Path.of("uploads").toAbsolutePath().toUri().toString().replaceAll("/?$", "/"));
    }
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(accounts);
    }
}
