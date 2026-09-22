package com.example.java_weather_system.modules.weather.DTO.forecast.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


//完整响应DTO
@Data
@Builder
@NoArgsConstructor   // ← 必须添加
@AllArgsConstructor  // ← 必须添加（配合 @Builder）
@JsonIgnoreProperties(ignoreUnknown = true)  // 忽略未知字段，增强健壮性
public class WeatherForecastResponseDTO {
    private Long regionId;
    private String regionName;
    private List<DailyForecastResponseDTO> forecasts;
}
