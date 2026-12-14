package com.example.java_weather_system.infrastructure.geoserver;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * GeoServer 连接配置。
 *
 * <p>绑定 application.yml 中 {@code app.geoserver.*} 前缀的属性。
 *
 * <p>注意：{@link #password} 不要硬编码在 yml 里，生产环境应从
 * 环境变量或配置中心注入。
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.geoserver")
public class GeoServerConfig {

    /** GeoServer 基地址，不含末尾斜杠 */
    private String url = "http://localhost:8080/geoserver";

    /** 管理员用户名 */
    private String user = "admin";

    /**
     * 管理员密码。
     *
     * <p>不设任何默认值：密码只能由 {@code app.geoserver.password}（即环境变量
     * ${GeoServer}）注入，避免把可用凭据写死在源码里随仓库公开。
     */
    private String password = "";

    /** 默认 workspace（项目专属命名空间） */
    private String workspace = "polaris";

    /** 连接超时（毫秒） */
    private Duration connectTimeout = Duration.ofSeconds(5);

    /** 读取超时（毫秒） */
    private Duration readTimeout = Duration.ofSeconds(30);

    /**
     * 是否在应用启动时自动初始化 GeoServer。
     * 生产环境建议 true，本地开发如果没启 GeoServer 可以设 false 避免启动失败。
     */
    private boolean autoInit = true;
}