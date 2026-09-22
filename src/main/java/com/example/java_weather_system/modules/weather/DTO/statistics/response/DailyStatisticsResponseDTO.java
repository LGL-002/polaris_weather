package com.example.java_weather_system.modules.weather.DTO.statistics.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class DailyStatisticsResponseDTO {
    private LocalDate date;
    private BigDecimal avgTemperature;
    private BigDecimal maxTemperature;
    private BigDecimal minTemperature;
    private BigDecimal avgHumidity;
    private BigDecimal avgWindSpeed;
    private BigDecimal totalPrecipitation;
    private Integer dataCount;  // 当天有效数据条数
}
