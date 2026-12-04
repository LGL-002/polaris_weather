package com.example.java_weather_system.modules.weather.service.impl;

import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.common.util.CsvHeaderUtils;
import com.example.java_weather_system.infrastructure.filehandler.FileUploadService;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherCsvUploadCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherCsvUploadResponseDTO;
import com.example.java_weather_system.modules.weather.entity.WeatherData;
import com.example.java_weather_system.modules.weather.service.WeatherCsvUploadService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class WeatherCsvUploadServiceImpl implements WeatherCsvUploadService {

    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;
    private static final int BATCH_SIZE = 1000;
    private static final String DATA_SOURCE = "CSV";
    private static final String SUB_DIR = "csv/import";
    private static final ZoneOffset DEFAULT_ZONE = ZoneOffset.ofHours(8);

    private static final DateTimeFormatter[] TIME_FORMATTERS = {
            DateTimeFormatter.ISO_OFFSET_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd")
    };

    @Resource
    private FileUploadService fileUploadService;

    // ★ 注入放在同包的辅助类
    @Resource
    private WeatherDataBatchInserter batchInserter;

    @Resource
    private RegionService regionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WeatherCsvUploadResponseDTO upload(MultipartFile file, WeatherCsvUploadCommandDTO cmd) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "文件不能为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ResultCode.CSV_FILE_TOO_LARGE, "CSV 文件不能超过 50MB");
        }

        long startTime = System.currentTimeMillis();

        FileUploadService.UploadResult uploadResult = fileUploadService.upload(file, SUB_DIR);
        String storedPath = uploadResult.getStoredFile().getPath();

        registerDeleteAfterCommit(storedPath);

        try {
            byte[] content = fileUploadService.load(storedPath);
            WeatherCsvUploadResponseDTO result = parseAndInsert(content, cmd);
            result.setElapsedMs(System.currentTimeMillis() - startTime);
            result.setDataSource(DATA_SOURCE);
            return result;
        } catch (BusinessException e) {
            // ★ 修改点：发生业务异常时，立刻清理刚落盘的垃圾文件
            safeDeleteFile(storedPath);
            throw e;
        } catch (Exception e) {
            log.error("CSV 导入失败", e);
            safeDeleteFile(storedPath);
            throw new BusinessException(ResultCode.CSV_ROW_ERROR, "CSV 导入失败: " + e.getMessage());
        }
    }

    //私有方法

    private WeatherCsvUploadResponseDTO parseAndInsert(byte[] content, WeatherCsvUploadCommandDTO cmd) throws Exception {
        int totalRows = 0;
        int inserted = 0;

        Set<Long> existingRegionIds = regionService.lambdaQuery()
                .eq(Region::isDeleted, false) // 建议加上，过滤掉已软删除的区域
                .list()                          // 调用 IService 自带的 list 方法
                .stream()
                .map(Region::getId)
                .collect(Collectors.toSet());

        // ★ 探测文件编码
        Charset charset = detectCharset(content);
        log.info("CSV 文件编码探测结果: {}", charset.name());

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(content), charset))) {

            String headerLine = reader.readLine();
            if (headerLine == null) throw new BusinessException(ResultCode.CSV_EMPTY, "文件为空");
            Map<String, Integer> columnIndex = parseHeader(headerLine);

            List<WeatherData> batch = new ArrayList<>(BATCH_SIZE);
            String line;
            int lineNum = 1;

            while ((line = reader.readLine()) != null) {
                lineNum++;
                if (line.isBlank()) continue;
                totalRows++;

                WeatherData wd = parseRow(line, columnIndex, lineNum, cmd, existingRegionIds);
                batch.add(wd);

                if (batch.size() >= BATCH_SIZE) {
                    inserted += batchInserter.insertBatch(batch, DATA_SOURCE);
                    batch.clear();
                }
            }

            if (!batch.isEmpty()) {
                inserted += batchInserter.insertBatch(batch, DATA_SOURCE);
            }
        }

        return WeatherCsvUploadResponseDTO.builder()
                .totalRows(totalRows)
                .inserted(inserted)
                .skipped(totalRows - inserted)
                .errors(new ArrayList<>())
                .build();
    }

    private Map<String, Integer> parseHeader(String headerLine) {
        String[] rawHeaders = headerLine.replace("\r", "").replace("\ufeff", "").split(",", -1);
        Map<String, Integer> index = new HashMap<>();

        for (int i = 0; i < rawHeaders.length; i++) {
            String raw = rawHeaders[i].trim();
            if (raw.isEmpty()) continue;
            String normalized = CsvHeaderUtils.normalize(raw);
            if (CsvHeaderUtils.SUPPORTED_COLUMNS.contains(normalized)) {
                index.put(normalized, i);
            }
        }
        if (!index.containsKey("observed_at")) {
            throw new BusinessException(ResultCode.CSV_INVALID_HEADER, "缺少必需列 observed_at");
        }
        return index;
    }

    private WeatherData parseRow(String line, Map<String, Integer> idx, int lineNum,
                                 WeatherCsvUploadCommandDTO cmd, Set<Long> existingRegionIds) {
        String[] cols = line.split(",", -1);

        Long regionId = readLong(cols, idx, "region_id");
        if (regionId == null) regionId = cmd.getDefaultRegionId();
        if (regionId == null) throw new BusinessException(ResultCode.PARAM_ERROR, "缺少 region_id");
        if (!existingRegionIds.contains(regionId)) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, "区域不存在: region_id=" + regionId);
        }

        String rawTime = readString(cols, idx, "observed_at");
        if (rawTime == null) throw new BusinessException(ResultCode.PARAM_ERROR, "observed_at 为空");

        return WeatherData.builder()
                .regionId(regionId)
                .observedAt(parseTime(rawTime))
                .dataSource(DATA_SOURCE)
                .temperature(readDecimal(cols, idx, "temperature"))
                .humidity(readDecimal(cols, idx, "humidity"))
                .windSpeed(readDecimal(cols, idx, "wind_speed"))
                .windDirection(readString(cols, idx, "wind_direction"))
                .windScale(readInteger(cols, idx, "wind_scale"))
                .windGust(readDecimal(cols, idx, "wind_gust"))
                .precipitation(readDecimal(cols, idx, "precipitation"))
                .precipIntensity(readDecimal(cols, idx, "precip_intensity"))
                .precipType(readString(cols, idx, "precip_type"))
                .feelsLike(readDecimal(cols, idx, "feels_like"))
                .dewPoint(readDecimal(cols, idx, "dew_point"))
                .conditionText(readString(cols, idx, "condition_text"))
                .conditionCode(readString(cols, idx, "condition_code"))
                .pressure(readDecimal(cols, idx, "pressure"))
                .visibility(readInteger(cols, idx, "visibility"))
                .cloudCover(readDecimal(cols, idx, "cloud_cover"))
                .uvIndex(readInteger(cols, idx, "uv_index"))
                .build();
    }

    private OffsetDateTime parseTime(String value) {
        for (DateTimeFormatter fmt : TIME_FORMATTERS) {
            try {
                if (fmt == DateTimeFormatter.ISO_OFFSET_DATE_TIME) {
                    return OffsetDateTime.parse(value, fmt);
                }
                return LocalDateTime.parse(value, fmt).atOffset(DEFAULT_ZONE);
            } catch (DateTimeParseException ignore) {}
        }
        // 纯日期（yyyy-MM-dd）没有时间部分，LocalDateTime.parse 一定失败，
        // 需要单独按 LocalDate 解析后补 00:00，否则「2026-08-01」这种常见写法会被误判为非法
        try {
            return LocalDate.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                    .atStartOfDay()
                    .atOffset(DEFAULT_ZONE);
        } catch (DateTimeParseException ignore) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "时间格式无法识别: " + value);
        }
    }

    private Long readLong(String[] cols, Map<String, Integer> idx, String col) {
        Integer i = idx.get(col);
        if (i == null || i >= cols.length) return null;
        String raw = cols[i].trim();
        if (raw.isEmpty()) return null;
        try { return Long.parseLong(raw); }
        catch (NumberFormatException e) { throw new BusinessException(ResultCode.PARAM_ERROR, col + " 不是有效整数: " + raw); }
    }

    private BigDecimal readDecimal(String[] cols, Map<String, Integer> idx, String col) {
        Integer i = idx.get(col);
        if (i == null || i >= cols.length) return null;
        String raw = cols[i].trim();
        if (raw.isEmpty()) return null;
        try { return new BigDecimal(raw); }
        catch (NumberFormatException e) { throw new BusinessException(ResultCode.PARAM_ERROR, col + " 不是有效数字: " + raw); }
    }

    private Integer readInteger(String[] cols, Map<String, Integer> idx, String col) {
        Integer i = idx.get(col);
        if (i == null || i >= cols.length) return null;
        String raw = cols[i].trim();
        if (raw.isEmpty()) return null;
        try { return Integer.parseInt(raw); }
        catch (NumberFormatException e) { throw new BusinessException(ResultCode.PARAM_ERROR, col + " 不是有效整数: " + raw); }
    }

    private String readString(String[] cols, Map<String, Integer> idx, String col) {
        Integer i = idx.get(col);
        if (i == null || i >= cols.length) return null;
        String raw = cols[i].trim();
        return raw.isEmpty() ? null : raw;
    }

    private void registerDeleteAfterCommit(String path) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try { fileUploadService.delete(path); }
                catch (Exception e) { log.warn("CSV 临时文件清理失败: {}", path, e); }
            }
        });
    }
    // 辅助方法：静默删除，避免因为删除失败覆盖了原本的解析异常
    private void safeDeleteFile(String path) {
        try {
            fileUploadService.delete(path);
            log.debug("导入失败，已清理临时文件: {}", path);
        } catch (Exception e) {
            log.warn("清理临时文件失败，需人工处理: {}", path, e);
        }
    }
    /**
     * 自动探测文件编码。
     * 如果是 UTF-8 返回 UTF-8，如果是 GBK 返回 GBK。
     */
    private Charset detectCharset(byte[] bytes) {
        // 1. 检查是否有 BOM 头 (UTF-8 with BOM)
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF
                && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF) {
            return StandardCharsets.UTF_8;
        }

        // 2. 尝试用 UTF-8 解码，如果报错（遇到无法识别的字节），说明不是 UTF-8
        CharsetDecoder utf8Decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            utf8Decoder.decode(ByteBuffer.wrap(bytes));
            return StandardCharsets.UTF_8;
        } catch (CharacterCodingException e) {
            // 解码失败，说明大概率是 GBK (中文 Windows 默认编码)
            return Charset.forName("GBK");
        }
    }
}