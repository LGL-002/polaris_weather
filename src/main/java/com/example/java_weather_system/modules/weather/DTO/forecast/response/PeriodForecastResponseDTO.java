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

//时段预报DTO(白天/夜间共用)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PeriodForecastResponseDTO {

    @JsonProperty("forecastStartTime")
    private OffsetDateTime startTime;

    @JsonProperty("forecastEndTime")
    private OffsetDateTime endTime;

    @JsonProperty("condition")
    private ConditionDTO condition;

    @JsonProperty("temperatureMax")
    private ValueUnitDTO<BigDecimal> tempMax;      // ✅ 改为对象

    @JsonProperty("temperatureMin")
    private ValueUnitDTO<BigDecimal> tempMin;      // ✅ 改为对象

    @JsonProperty("wind")
    private WindDTO wind;

    @JsonProperty("windGustMax")
    private ValueUnitDTO<BigDecimal> windGustMax;  // ✅ 改为对象

    @JsonProperty("precipitation")
    private PrecipitationDTO precipitation;

    @JsonProperty("cloudCover")
    private BigDecimal cloudCover;

    @JsonProperty("humidity")
    private BigDecimal humidity;

    // ========== 内部类 ==========

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConditionDTO {
        private String text;
        private String code;
        private String icon;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WindDTO {
        private WindDirectionDTO direction;
        private ValueUnitDTO<BigDecimal> speed;
        private Integer scale;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WindDirectionDTO {
        private Integer degree;
        private String compass;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PrecipitationDTO {
        private ValueUnitDTO<BigDecimal> amount;
        private BigDecimal probability;
        private String type;
    }
}
