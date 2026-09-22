package com.example.java_weather_system.modules.weather.service;

import com.example.java_weather_system.modules.weather.DTO.statistics.command.WeatherStatisticsCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.statistics.response.WeatherStatisticsResponseDTO;

public interface WeatherStatisticsService {
    /**
     * 获取天气统计信息
     */
    WeatherStatisticsResponseDTO getStatistics(WeatherStatisticsCommandDTO commandDTO);
}
