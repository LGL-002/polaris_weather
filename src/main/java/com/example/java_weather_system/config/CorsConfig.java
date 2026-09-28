package com.example.java_weather_system.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class CorsConfig {

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // 允许的前端源（开发阶段可以用 patterns，支持通配符）
        config.setAllowedOriginPatterns(List.of(
                "http://localhost:*",      // Vite / CRA / 任意本地端口
                "http://127.0.0.1:*"
        ));

        // 允许的方法
        config.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"
        ));

        // 允许的请求头（Authorization 必须放行，否则 JWT 传不进来）
        config.setAllowedHeaders(List.of("*"));

        // 允许前端读取的响应头（下载接口要用 Content-Disposition 取文件名）
        config.setExposedHeaders(List.of(
                "Content-Disposition", "Content-Length", "Content-Type"
        ));

        // 允许携带凭证（如果前端用 cookie 存 token，必须开）
        config.setAllowCredentials(true);

        // 预检结果缓存 1 小时，减少 OPTIONS 请求
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}