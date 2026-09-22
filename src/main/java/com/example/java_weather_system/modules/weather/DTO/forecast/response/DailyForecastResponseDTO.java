package com.example.java_weather_system.modules.weather.DTO.forecast.response;


import com.example.java_weather_system.common.DTO.ValueUnitDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

//每日预报响应DTO
@Data
@Builder
@NoArgsConstructor   // ← 必须添加
@AllArgsConstructor  // ← 必须添加（配合 @Builder）
@JsonIgnoreProperties(ignoreUnknown = true)  // 忽略未知字段，增强健壮性
public class DailyForecastResponseDTO {
    private OffsetDateTime forecastStartTime;
    private OffsetDateTime forecastEndTime;

    @JsonProperty("astro")
    private AstroResponseDTO astro;

    @JsonProperty("temperatureMax")
    private ValueUnitDTO<BigDecimal> tempMax;      // ✅ 改为对象

    @JsonProperty("temperatureMin")
    private ValueUnitDTO<BigDecimal> tempMin;      // ✅ 改为对象

    @JsonProperty("temperatureAvg")
    private ValueUnitDTO<BigDecimal> tempAvg;      // ✅ 改为对象

    private Integer uvIndexMax;

    @JsonProperty("daytime")
    private PeriodForecastResponseDTO daytime;

    @JsonProperty("nighttime")
    private PeriodForecastResponseDTO nighttime;
}
