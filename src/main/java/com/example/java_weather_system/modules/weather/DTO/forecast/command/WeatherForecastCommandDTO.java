package com.example.java_weather_system.modules.weather.DTO.forecast.command;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class WeatherForecastCommandDTO {
    @NotNull(message = "区域ID不能为空")
    private Long regionId;

    @Min(value = 1, message = "预报天数最小为1")
    @Max(value = 10, message = "预报天数最大为10")
    private Integer days = 7;//默认7天
}
