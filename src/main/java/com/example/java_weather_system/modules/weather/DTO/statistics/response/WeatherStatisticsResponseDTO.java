package com.example.java_weather_system.modules.weather.DTO.statistics.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class WeatherStatisticsResponseDTO {
    private Long regionId;
    private String regionName;
    private String groupBy;        // daily / monthly / yearly
    private String metric;         // temperature / humidity / ...
    private String statType;       // avg / max / min / sum
    private List<?> statistics;    // 泛型列表，实际为 DailyStatistics 或 MonthlyStatistics
}