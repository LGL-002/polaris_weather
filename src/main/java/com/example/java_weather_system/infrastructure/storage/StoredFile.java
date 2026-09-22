package com.example.java_weather_system.infrastructure.storage;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class StoredFile {
    private String path;          // 存储路径
    private String originalName;  // 原始文件名
    private long size;            // 字节数
    private String hash;          // MD5/SHA-256，用于去重
    private String extension;     // 扩展名（如 geojson、tif）
    private String contentType;   // MIME 类型
}
