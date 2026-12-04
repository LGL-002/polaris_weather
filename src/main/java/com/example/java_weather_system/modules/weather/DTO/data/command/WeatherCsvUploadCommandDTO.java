package com.example.java_weather_system.modules.weather.DTO.data.command;

import lombok.Data;

/**
 * 气象观测数据 CSV 上传参数。
 */
@Data
public class WeatherCsvUploadCommandDTO {

    /**
     * 默认区域 ID。
     *
     * <p>当 CSV 没有 {@code region_id} 列时使用。
     * <p>如果 CSV 有 {@code region_id} 列，则以 CSV 的为准。
     */
    private Long defaultRegionId;
}
