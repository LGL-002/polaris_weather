package com.example.java_weather_system.modules.weather.DTO.statistics.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class MonthlyStatisticsResponseDTO {
    private Integer year;
    private Integer month;
    private BigDecimal avgTemperature;
    private BigDecimal maxTemperature;
    private BigDecimal minTemperature;
    private BigDecimal avgHumidity;
    private BigDecimal avgWindSpeed;
    private BigDecimal totalPrecipitation;
    private Integer dataCount;
}