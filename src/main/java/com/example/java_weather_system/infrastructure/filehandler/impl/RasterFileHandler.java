package com.example.java_weather_system.infrastructure.filehandler.impl;

import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.infrastructure.filehandler.FileMetadata;
import com.example.java_weather_system.infrastructure.filehandler.FileTypeHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * GeoTIFF 文件处理器（最简版）。
 *
 * <p><b>职责边界</b>：
 * <ul>
 *     <li>✅ 校验 TIFF 文件头（magic number）</li>
 *     <li>✅ 文件大小合理性检查</li>
 *     <li>❌ <b>不做</b>栅格元数据解析（宽高、CRS、bbox）—— 交给 GeoServer 发布后查询</li>
 *     <li>❌ <b>不做</b>GDAL 重投影/压缩/金字塔 —— 未来按需引入</li>
 * </ul>
 *
 * <p><b>为什么不做 GDAL 预处理？</b>
 * 最简版优先保证"能上传、能发布、能渲染"这条链路跑通。
 * 预处理是优化项，等真正遇到性能问题（大文件、慢渲染）再加。
 * 这样代码依赖最少——不需要用户本地安装 GDAL。
 *
 * <p><b>TIFF 文件头格式</b>（前 4 字节）：
 * <pre>
 *   小端（Intel）: II*\0  → 0x49 0x49 0x2A 0x00
 *   大端（Motorola）: MM\0*  → 0x4D 0x4D 0x00 0x2A
 * </pre>
 */
@Slf4j
@Component
public class RasterFileHandler implements FileTypeHandler {

    private static final int MIN_TIFF_SIZE = 1024;

    @Override
    public boolean supports(String originalName, String contentType){
        if (originalName == null) return false;
        String lower =  originalName.toLowerCase();
        return lower.endsWith(".tif") || lower.endsWith(".tiff");
    }

    @Override
    public String getType(){
        return "geotiff";
    }

    @Override
    public FileMetadata validateAndParse(byte[] content, String originalName){
        // 1.大小检验
        if (content.length < MIN_TIFF_SIZE){
            throw new BusinessException(ResultCode.PARAM_ERROR,
                    "文件过小,不是有效的GeoTIFF: " + content.length + "字节");
        }

        // 2.TIFF文件头校验
        if (!isTiffHeader(content)){
            throw new BusinessException(ResultCode.PARAM_ERROR,
                    "文件不是合法的 TIFF 格式（magic number 校验失败）");
        }
        // ---------- 3. 返回最小元数据 ----------
        // 最简版不解析栅格内部信息，只标记文件类型和大小。
        // 栅格元数据（bbox、宽高、CRS）将在 GeoServer 发布后查询填充。
        log.info("GeoTIFF 校验通过: name={}, size={}B",
                originalName, content.length);
        return FileMetadata.builder()
                .type("geotiff")
                .geomType("Raster")
                .featureCount(1)
                .extra(Map.of(
                        "fileSize",content.length,
                        "format","geotiff"
                ))
                .build();
    }
    /*
    * 校验TIFF文件头 (前4字节 magic number)
    * */
    private Boolean isTiffHeader(byte[] content){
        if (content.length < 4)return false;
        // 小端: II(0x49) +42(0x2A 0x00)
        boolean littleEndian = content[0] == 0x49 && content[1] == 0x49
                && content[2] == 0x2A && content[3] == 0x00;
        // 大端: MM(0x4D) + 42(0x00 0x2A)
        boolean bigEndian = content[0] == 0x4D && content[1] == 0x4D
                && content[2] == 0x00 && content[3] == 0x2A;
        return littleEndian || bigEndian;
    }
}
