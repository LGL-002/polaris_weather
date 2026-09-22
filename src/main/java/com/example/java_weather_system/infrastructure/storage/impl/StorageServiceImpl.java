package com.example.java_weather_system.infrastructure.storage.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.infrastructure.storage.StorageConfig;
import com.example.java_weather_system.infrastructure.storage.StorageService;
import com.example.java_weather_system.infrastructure.storage.StoredFile;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class StorageServiceImpl implements StorageService {

    @Resource
    private StorageConfig storageConfig;

    // 存储文件
    @Override
    public StoredFile store(byte[] content, String originalName, String subDir) {
        try {
            // 1. 清洗并拼装文件名：UUID_原始名.扩展名
            String uuid = UUID.randomUUID().toString().replace("-", "");
            String safeName = sanitizeFileName(originalName);
            String extension = FileUtil.extName(originalName);
            String baseName = FileUtil.mainName(safeName);
            if (baseName.length() > 50) {
                baseName = baseName.substring(0, 50);
            }
            String fileName = uuid + "_" + baseName
                    + (extension.isEmpty() ? "" : "." + extension);

            // 2. 目录：rootDir/subDir/  （不再把文件名当目录）
            Path dirPath = Paths.get(storageConfig.getRootDir(), subDir);
            Files.createDirectories(dirPath);

            // 3. 完整路径
            Path filePath = dirPath.resolve(fileName);
            Files.write(filePath, content);
            // 存数据库前，把反斜杠统一转成正斜杠
            String dbPath = filePath.toString().replace("\\", "/");
            // 4. 哈希
            String hash = DigestUtil.md5Hex(content);

            return StoredFile.builder()
                    .path(dbPath)
                    .originalName(originalName)
                    .size(content.length)
                    .hash(hash)
                    .extension(extension)
                    .build();
        } catch (IOException e) {
            log.error("文件保存失败: {}", originalName, e);
            throw new BusinessException(ResultCode.FILE_SAVE_FAILED);
        }
    }

    /**
     * 清洗文件名，防止路径遍历、非法字符、超长
     * 只保留：字母、数字、中文、下划线、点、短横线
     */
    private String sanitizeFileName(String name) {
        if (name == null) return "file";
        // 防止路径遍历：把 / \ 和 .. 替换掉
        String cleaned = name.replace("..", "_").replaceAll("[\\\\/]", "_");
        // 只保留合法字符
        return cleaned.replaceAll("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]", "_");
    }

    // 读取文件
    @Override
    public byte[] load(String path) {
        try {
            return Files.readAllBytes(Paths.get(path));
        } catch (IOException e) {
            throw new BusinessException(ResultCode.FILE_READ_ERROR);
        }
    }
    // 删除文件
    @Override
    public boolean delete(String path) {
        try {
            return Files.deleteIfExists(Paths.get(path));
        } catch (IOException e) {
            log.warn("文件删除失败: {}", path, e);
            return false;
        }
    }

    // 判断文件是否存在
    @Override
    public boolean exists(String path) {
        return Files.exists(Paths.get(path));
    }

    // 获取文件的访问 URL
    @Override
    public String getUrl(String path) {
        // 本地存储返回相对路径，未来可以改成 HTTP URL
        return path;
    }
}
