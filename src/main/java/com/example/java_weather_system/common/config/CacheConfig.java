package com.example.java_weather_system.common.config;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * 缓存配置。
 *
 * <p>使用 Spring Cache 抽象，底层 Caffeine（本地缓存）。
 * 未来切 Redis 只需换 `spring.cache.type` 配置。
 */
@EnableCaching
@Configuration
public class CacheConfig {
}
