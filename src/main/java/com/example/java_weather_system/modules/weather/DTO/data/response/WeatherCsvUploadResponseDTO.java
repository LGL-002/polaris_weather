package com.example.java_weather_system.modules.weather.DTO.data.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class WeatherCsvUploadResponseDTO {
    /** 解析的总行数（不含表头、不含空行） */
    private int totalRows;

    /** 实际插入数 */
    private int inserted;

    /** 跳过数（因 (region_id, observed_at) 冲突） */
    private int skipped;

    /** 数据来源标记（固定 CSV） */
    private String dataSource;

    /** 耗时（毫秒） */
    private long elapsedMs;

    /** 错误清单（全有或全无时为空；保留字段供未来"部分成功"使用） */
    private List<RowError> errors;

    @Data
    @Builder
    public static class RowError {
        /** 行号（从 1 开始，含表头为第 1 行） */
        private int rowNumber;
        /** 列名 */
        private String column;
        /** 错误描述 */
        private String message;
    }
}
