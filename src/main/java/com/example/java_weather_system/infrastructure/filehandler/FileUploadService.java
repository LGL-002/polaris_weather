package com.example.java_weather_system.infrastructure.filehandler;


import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.infrastructure.storage.StorageService;
import com.example.java_weather_system.infrastructure.storage.StoredFile;
import jakarta.annotation.Resource;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * 文件上传编排层：整个文件上传能力的对外唯一入口。
 *
 * <p>职责：
 * <ol>
 *     <li>按顺序编排"选处理器 → 校验解析 → 存储"三步</li>
 *     <li>对外暴露 load / delete 便捷方法给业务层</li>
 *     <li>把底层技术异常转译成业务异常</li>
 * </ol>
 *
 * <p>不负责：
 * <ul>
 *     <li>具体文件类型怎么解析（{@link FileTypeHandler}）</li>
 *     <li>字节存到哪（{@link StorageService}）</li>
 *     <li>业务表怎么入库（业务层）</li>
 * </ul>
 *
 * <p>注意：本类不加 {@code @Transactional}。
 * 文件存储不受数据库事务控制，加了反而难清理。
 * 事务由业务层管理，文件清理由业务层 catch 处理。
 */
@Slf4j
@Service
public class FileUploadService {

    @Resource
    private FileTypeHandlerRegistry handlerRegistry;

    @Resource
    private StorageService storageService;

    // ==================== 对外入口 ====================

    /**
     * 通用上传入口。
     *
     * <p>执行顺序严格固定：
     * <pre>
     *   ① 读字节（只读一次）
     *   ② 选处理器（按扩展名 + MIME）
     *   ③ 校验并解析（失败即抛，文件不落盘）
     *   ④ 存储（落盘 + 算 hash）
     * </pre>
     *
     * @param file   上传的文件
     * @param subDir 存储子目录，如 "geojson/110000"
     * @return 上传结果（存储信息 + 元数据）
     */
    public UploadResult upload(MultipartFile file, String subDir) {
        // ---- ① 前置校验 & 读字节 ----
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.FILE_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            throw new BusinessException(ResultCode.INVALID_FILE_TYPE);
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            log.error("读取上传文件失败: {}", originalName, e);
            throw new BusinessException(ResultCode.FILE_READ_ERROR);
        }

        // ---- ② 选处理器 ----
        // 找不到匹配处理器 → 抛 UNSUPPORTED_FILE_TYPE
        FileTypeHandler handler = handlerRegistry.resolve(originalName, file.getContentType());
        log.debug("命中处理器: type={}, file={}", handler.getType(), originalName);

        // ---- ③ 校验并解析 ----
        // 校验失败会抛 BusinessException，此时文件还未落盘，无需清理
        FileMetadata metadata = handler.validateAndParse(content, originalName);

        // ---- ④ 存储 ----
        StoredFile storedFile = storageService.store(content, originalName, subDir);

        log.info("文件上传成功: type={}, path={}, size={}B, hash={}",
                metadata.getType(), storedFile.getPath(),
                storedFile.getSize(), storedFile.getHash());

        return UploadResult.builder()
                .storedFile(storedFile)
                .metadata(metadata)
                .build();
    }

    public UploadResult upload(MultipartFile file, String subDir, String expectedType) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        try {
            byte[] content = file.getBytes();
            String originalName = file.getOriginalFilename();
            String contentType = file.getContentType();

            // 1. 选 Handler
            FileTypeHandler handler = handlerRegistry.resolve(originalName, contentType);

            // 2. ★ 显式类型校验
            if (expectedType != null && !expectedType.equals(handler.getType())) {
                throw new BusinessException(ResultCode.UNSUPPORTED_GEOMETRY_TYPE,
                        String.format("文件类型不匹配：期望 %s，实际 %s（文件名：%s）",
                                expectedType, handler.getType(), originalName));
            }

            // 3. 校验 + 解析
            FileMetadata metadata = handler.validateAndParse(content, originalName);

            // 4. 存储
            StoredFile storedFile = storageService.store(content, originalName, subDir);

            return UploadResult.builder()
                    .storedFile(storedFile)
                    .metadata(metadata)
                    .build();
        } catch (IOException e) {
            throw new RuntimeException("文件读取失败", e);
        }
    }

    // ==================== 业务层便捷方法 ====================

    /**
     * 读文件内容（业务层写 PostGIS 时用，避免业务层直接依赖 StorageService）
     */
    public byte[] load(String path) {
        return storageService.load(path);
    }

    /**
     * 删除文件（业务层入库失败时清理用）
     */
    public boolean delete(String path) {
        return storageService.delete(path);
    }

    /**
     * 判断文件是否存在
     */
    public boolean exists(String path) {
        return storageService.exists(path);
    }

    // ==================== 返回结果 ====================

    @Data
    @Builder
    public static class UploadResult {
        /** 存储结果：路径、大小、hash、扩展名 */
        private StoredFile storedFile;
        /** 解析结果：type、bbox、featureCount、extra */
        private FileMetadata metadata;
    }
}
