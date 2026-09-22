package com.example.java_weather_system.infrastructure.filehandler;

/**
 * 文件类型处理器：按类型校验并解析文件
 *
 * <p>职责边界：
 * <ul>
 *     <li>只关心"这段字节是不是我这种类型" → {@link #supports}</li>
 *     <li>只关心"我是什么类型"           → {@link #getType}</li>
 *     <li>只关心"内容对不对、能解析出什么" → {@link #validateAndParse}</li>
 * </ul>
 *
 * <p>不负责：文件存储、调用时机、元数据如何使用。
 *
 * <p>扩展方式：新增实现类并加 {@code @Component}，
 * {@link FileTypeHandlerRegistry} 会自动发现。
 */
public interface FileTypeHandler {

    /**
     * 是否能处理该文件（根据扩展名 / MIME / 内容判定）
     */
    boolean supports(String originalName, String contentType);

    /**
     * 文件类型标识，如 geojson、raster、csv
     */
    String getType();

    /**
     * 校验文件内容并解析元数据。
     *
     * <p>校验失败时抛 {@link com.example.java_weather_system.common.exception.BusinessException}。
     * <p>调用方保证文件尚未落盘，异常即中断。
     *
     * @param content      文件字节
     * @param originalName 原始文件名（用于错误提示 / 二次判定）
     * @return 解析出的元数据
     */
    FileMetadata validateAndParse(byte[] content, String originalName);
}
