package com.example.java_weather_system.modules.stats.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 天气趋势响应。
 */
@Data
@Builder
public class WeatherTrendDTO {

    private String metric;
    private String unit;
    private String statType;
    private String regionName;

    private List<TrendPoint> points;

    @Data
    @Builder
    public static class TrendPoint {
        /** 时间桶（按 statType 对齐） */
        private OffsetDateTime bucket;
        private Double avg;
        private Double max;
        private Double min;
        private Long count;
    }
}
