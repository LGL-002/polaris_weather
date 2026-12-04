package com.example.java_weather_system.modules.weather.DTO.data.response;

import com.example.java_weather_system.common.DTO.ValueUnitDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor   // ← 必须添加
@AllArgsConstructor  // ← 必须添加（配合 @Builder）
@JsonIgnoreProperties(ignoreUnknown = true)
public class WeatherDataCurrentResponseDTO {
    // 天气现象
    @JsonProperty("condition")
    private ConditionDTO condition;

    // 温度
    private ValueUnitDTO<BigDecimal> temperature;

    // 体感温度
    private ValueUnitDTO<BigDecimal> feelsLike;

    // 湿度
    private BigDecimal humidity;

    // 风
    private WindDTO wind;

    // 阵风
    private ValueUnitDTO<BigDecimal> windGust;

    // 降水
    private PrecipitationDTO precipitation;

    // 气压
    private ValueUnitDTO<BigDecimal> pressure;

    // 能见度
    private ValueUnitDTO<Integer> visibility;

    // 露点温度
    private ValueUnitDTO<BigDecimal> dewPoint;

    // 云量
    private BigDecimal cloudCover;

    // 紫外线指数
    private Integer uvIndex;

    // ===== 内部类 =====

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ConditionDTO {
        private String text;   // 天气现象描述
        private String code;   // 天气现象代码
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WindDTO {
        private DirectionDTO direction;
        private ValueUnitDTO<BigDecimal> speed;
        private Integer scale;  // 风力等级
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DirectionDTO {
        private Integer degree;
        private String compass;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PrecipitationDTO {
        private ValueUnitDTO<BigDecimal> amount;     // 累计一小时降水量
        private ValueUnitDTO<BigDecimal> intensity;  // 降水强度
        private String type;             // 降水类型
    }
}
