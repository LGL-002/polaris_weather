package com.example.java_weather_system.modules.weather.service;

import com.example.java_weather_system.modules.weather.DTO.forecast.command.WeatherForecastCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.WeatherForecastResponseDTO;

public interface WeatherForecastService {
    /**
     * 获取天气预报（查询数据库，若无则调用 API 拉取）
     */
    WeatherForecastResponseDTO getForecast(WeatherForecastCommandDTO commandDTO);
    /**
     * 刷新指定区域的预报数据（从 API 拉取并保存）
     */
    void refreshForecast(Long regionId);

    /**
     * 刷新所有区域的预报数据（定时任务用）
     */
    void refreshAllForecasts();
}
