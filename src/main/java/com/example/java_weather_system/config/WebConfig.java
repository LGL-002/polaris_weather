package com.example.java_weather_system.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置类
 * 负责统一管理 API 路径前缀、跨域配置等
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    /**
     * 配置路径匹配规则
     * 为所有 @RestController 自动添加 /api/v1 前缀
     */
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(
                "/api/v1",                          // 统一路径前缀
                HandlerTypePredicate.forAnnotation(RestController.class)  // 仅对 @RestController 生效
        );
    }
}
