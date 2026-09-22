package com.example.java_weather_system.modules.weather.DTO.statistics.command;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class WeatherStatisticsCommandDTO {
    @NotNull(message = "regionId不能为空")
    private Long regionId;

    // 统计维度：daily / monthly / yearly
    private String groupBy = "daily";

    // 时间范围
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    // 统计指标：temperature / humidity / windSpeed / precipitation
    private String metric = "temperature";

    // 统计类型：avg / max / min / sum / count
    private String statType = "avg";

}
