package com.example.java_weather_system.modules.weather.DTO.forecast.command;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class WeatherForecastCommandDTO {
    @NotNull(message = "区域ID不能为空")
    private Long regionId;

    /**
     * 查询天数，默认 7。
     * <p>上限 15（和风天气 API 最多 15 天）。
     */
    @Min(value = 1, message = "天数不能小于 1")
    @Max(value = 15, message = "天数不能超过 15")
    private Integer days = 7;
}
