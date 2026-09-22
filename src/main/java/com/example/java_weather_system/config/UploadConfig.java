package com.example.java_weather_system.config;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

@Data
@Component
@ConfigurationProperties(prefix = "app.upload")
public class UploadConfig {
    /** GeoJSON 文件存储根目录 */
    private String geojsonDir;

    /** 单文件最大大小，支持 "10MB"、"1GB" 等写法 */
    private DataSize maxFileSize = DataSize.ofMegabytes(10); // 默认 10MB
}
