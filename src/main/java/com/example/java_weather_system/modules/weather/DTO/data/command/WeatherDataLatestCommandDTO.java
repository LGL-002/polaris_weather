package com.example.java_weather_system.modules.weather.DTO.data.command;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class WeatherDataLatestCommandDTO {
    @NotNull(message = "区域ID不能为空")
    private Long regionId;
}
