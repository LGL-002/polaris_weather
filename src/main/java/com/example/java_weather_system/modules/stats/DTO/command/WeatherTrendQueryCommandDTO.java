package com.example.java_weather_system.modules.stats.DTO.command;

import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 天气趋势查询参数。
 */
@Data
public class WeatherTrendQueryCommandDTO {

    /** 区域 ID，null 表示所有区域 */
    private Long regionId;

    /**
     * 指标：temperature / humidity / wind_speed / precipitation。
     * <p>默认 temperature。
     */
    @Pattern(regexp = "temperature|humidity|wind_speed|precipitation",
            message = "metric 必须是 temperature/humidity/wind_speed/precipitation 之一")
    private String metric = "temperature";

    /**
     * 统计粒度：HOUR / DAY / WEEK / MONTH。
     * <p>默认 DAY。
     */
    @Pattern(regexp = "HOUR|DAY|WEEK|MONTH",
            message = "statType 必须是 HOUR/DAY/WEEK/MONTH 之一")
    private String statType = "DAY";

    /** 起始时间（ISO 8601），默认 7 天前 */
    private OffsetDateTime from;

    /** 结束时间，默认现在 */
    private OffsetDateTime to;
}
