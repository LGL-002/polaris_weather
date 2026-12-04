package com.example.java_weather_system.modules.weather.DTO.data.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@Builder
public class WeatherDataListResponseDTO {

    private Long id;
    private Long regionId;

    // 所属地区名称（由 region 表关联填充）
    private String regionName;

    // 天气现象
    private String conditionText;
    private String conditionCode;

    // 温度
    private BigDecimal temperature;
    private BigDecimal feelsLike;

    // 湿度
    private BigDecimal humidity;

    // 风
    private String windDirection;
    private BigDecimal windSpeed;
    private Integer windScale;
    private BigDecimal windGust;

    // 降水
    private BigDecimal precipitation;
    private BigDecimal precipIntensity;
    private String precipType;

    // 气压
    private BigDecimal pressure;

    // 能见度
    private Integer visibility;

    // 露点温度
    private BigDecimal dewPoint;

    // 云量
    private BigDecimal cloudCover;

    // 紫外线指数
    private Integer uvIndex;

    // 观测时间
    private OffsetDateTime observedAt;

    // 入库时间
    private OffsetDateTime createdAt;
}
