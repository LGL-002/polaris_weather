package com.example.java_weather_system.modules.boundary.DTO.response;

import lombok.Builder;
import lombok.Data;

/**
 * 下载结果：只承载字节 + 文件名，由 Controller 组装 ResponseEntity。
 */
@Data
@Builder
public class AdminBoundaryDownloadDTO {

    /** 文件字节内容 */
    private byte[] content;

    /** 下载时显示的文件名（含扩展名，未 URL 编码） */
    private String filename;

    /** 文件大小（字节），方便 Controller 设置 Content-Length */
    private long size;
}
