package com.example.java_weather_system.infrastructure.storage;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.storage")
public class StorageConfig {
    /** 存储根目录 */
    private String rootDir = "./data/uploads";
    /** 存储类型：local / minio / oss */
    private String type = "local";
}
