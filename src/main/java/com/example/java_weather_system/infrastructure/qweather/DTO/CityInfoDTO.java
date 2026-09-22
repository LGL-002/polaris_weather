package com.example.java_weather_system.infrastructure.qweather.DTO;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class CityInfoDTO {
    private String name;      // 城市名称
    private String id;        // 地区编码 (Location ID)
    private BigDecimal lat;       // 纬度
    private BigDecimal lon;       // 经度
    private String landType;      // 地区类型
}
