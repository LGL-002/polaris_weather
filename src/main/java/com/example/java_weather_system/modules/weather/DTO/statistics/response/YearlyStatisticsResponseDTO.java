package com.example.java_weather_system.modules.weather.DTO.statistics.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/** 按年统计的单个聚合点：year 用于前端 x 轴标签。 */
@Data
@Builder
public class YearlyStatisticsResponseDTO {
    private Integer year;
    private BigDecimal avgTemperature;
    private BigDecimal maxTemperature;
    private BigDecimal minTemperature;
    private BigDecimal avgHumidity;
    private BigDecimal avgWindSpeed;
    private BigDecimal totalPrecipitation;
    private Integer dataCount;
}
