package com.example.java_weather_system.infrastructure.filehandler;


import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 处理器注册表：策略模式的选择器。
 *
 * <p>Spring 启动时把所有 {@link FileTypeHandler} 实现注入到 {@link #handlers}。
 */
@Slf4j
@Component
public class FileTypeHandlerRegistry {

    private final List<FileTypeHandler> handlers;

    public FileTypeHandlerRegistry(List<FileTypeHandler> handlers) {
        this.handlers = handlers;
    }

    /**
     * 上传时：根据文件名 + MIME 正向选择处理器
     */
    public FileTypeHandler resolve(String originalName, String contentType) {
        return handlers.stream()
                .filter(h -> h.supports(originalName, contentType))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        ResultCode.FILE_TYPE_NOT_SUPPORTED));
    }

    /**
     * 下载 / 删除时：根据类型标识反向查找处理器
     */
    public FileTypeHandler getByType(String type) {
        return handlers.stream()
                .filter(h -> h.getType().equals(type))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        ResultCode.FILE_TYPE_NOT_SUPPORTED));
    }
}
