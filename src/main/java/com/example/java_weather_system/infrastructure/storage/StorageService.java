package com.example.java_weather_system.infrastructure.storage;

public interface StorageService {
    /**
     * 保存文件
     * @param content 文件字节
     * @param originalName 原始文件名（用于提取扩展名）
     * @param subDir 子目录（如 "geojson/1"）
     * @return 存储结果（路径、大小、哈希）
     */
    StoredFile store(byte[] content, String originalName, String subDir);

    /**
     * 读取文件内容
     */
    byte[] load(String path);

    /**
     * 删除文件
     */
    boolean delete(String path);

    /**
     * 判断文件是否存在
     */
    boolean exists(String path);

    /**
     * 获取文件的访问 URL（本地返回相对路径，云存储返回预签名 URL）
     */
    String getUrl(String path);
}
