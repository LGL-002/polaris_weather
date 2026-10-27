package com.example.java_weather_system.infrastructure.filehandler.impl;

import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.common.util.CsvHeaderUtils;
import com.example.java_weather_system.infrastructure.filehandler.FileMetadata;
import com.example.java_weather_system.infrastructure.filehandler.FileTypeHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.reflect.Array;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * CSV 文件处理器。
 *
 * <p><b>职责边界</b>：
 * <ul>
 *     <li>✅ 校验文件扩展名</li>
 *     <li>✅ 校验表头（必需列 + 别名映射）</li>
 *     <li>❌ <b>不做</b>行级解析 —— 交给 {@code WeatherCsvUploadServiceImpl} 流式处理</li>
 * </ul>
 *
 * <p><b>为什么不做行级解析？</b>
 * CSV 可能有几十万行，全部解析会消耗大量内存。
 * 业务层用 {@code BufferedReader} 流式处理更高效。
 *
 * <p><b>表头映射复用</b>：{@link CsvHeaderUtils#HEADER_ALIAS}，
 * 保证表头校验和行解析的列名一致。
 */
@Slf4j
@Component
public class CsvFileHandler implements FileTypeHandler {
    @Override
    public boolean supports(String originalName, String contentType) {
        if (originalName == null) return false;
        return originalName.toLowerCase().endsWith(".csv");
    }

    @Override
    public String getType() {
        return "csv";
    }

    @Override
    public FileMetadata validateAndParse(byte[] content, String originalName) {
        // 1.基本校验
        if (content.length == 0){
            throw new BusinessException(ResultCode.CSV_EMPTY,"文件为空");
        }
        // 2.读取表头
        String fullText = new String(content, StandardCharsets.UTF_8);
        int firstNewLine = fullText.indexOf("\n");
        if (firstNewLine < 0){
            throw new BusinessException(ResultCode.CSV_EMPTY,"文件只有表头,无数据行");
        }
        String headerLine = fullText.substring(0, firstNewLine)
                .replace("\r","")
                .replace("\ufeff","") //去掉Excel编辑留下的BOM
                .trim();
        if (headerLine.isEmpty()){
            throw new BusinessException(ResultCode.CSV_INVALID_HEADER,"表头为空");
        }

        // 3.解析并规范化表头
        String[] rawHeaders = headerLine.split(",",-1);
        Set<String> normalizedHeaders = new LinkedHashSet<>();
        List<String> unknownColumns = new ArrayList<>();

        // ★ 添加这行打印，看看控制台输出的是什么
        log.info("解析到的原始表头: {}", java.util.Arrays.toString(rawHeaders));
        for (String raw : rawHeaders){
            String cleaned = raw.trim();
            if (cleaned.isEmpty())continue;
            String normalized = CsvHeaderUtils.normalize(cleaned);
            if (CsvHeaderUtils.SUPPORTED_COLUMNS.contains(normalized)){
                normalizedHeaders.add(normalized);
            }else{
                unknownColumns.add(normalized);
            }
        }

        if (!unknownColumns.isEmpty()){
            log.info("CSV 存在未识别的列 (将被忽略) : {}",unknownColumns);
        }

        // 4.必需列校验
        if(!normalizedHeaders.contains("observed_at")){
            throw new BusinessException(ResultCode.CSV_INVALID_HEADER,"缺少必须列 observed_at (观测时间)");
        }
        //region_id 允许缺失(由defaultRegionId兜底,业务层校验)

        if (normalizedHeaders.size() ==1){
            throw new BusinessException(ResultCode.CSV_INVALID_HEADER,"CSV至少需要 observed_at之外的一个数据列");
        }
        log.info("CSV表头校验通过: headers={},size={}B",normalizedHeaders,content.length);

        // 5.返回轻量元数据
        return FileMetadata.builder()
                .type("csv")
                .geomType(null)
                .bbox(null)
                .featureCount(0)
                .extra(Map.of(
                        "headers",normalizedHeaders,
                        "rawHeaders", Arrays.asList(rawHeaders),
                        "fileSize",content.length
                ))
                .build();
    }
}
