package com.example.java_weather_system.modules.weather.controller;

import com.example.java_weather_system.modules.weather.DTO.statistics.command.WeatherStatisticsCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.statistics.response.WeatherStatisticsResponseDTO;
import com.example.java_weather_system.modules.weather.service.WeatherStatisticsService;
import com.example.java_weather_system.common.response.Result;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/weather-data/statistics")
public class WeatherStatisticsController {
    @Resource
    private WeatherStatisticsService weatherStatisticsService;

    @GetMapping("/")
    @PreAuthorize("isAuthenticated()")
    public Result<WeatherStatisticsResponseDTO> getWeatherStatistics(@Valid WeatherStatisticsCommandDTO commandDTO) {
        WeatherStatisticsResponseDTO result = weatherStatisticsService.getStatistics(commandDTO);
        return Result.success(result);
    }
}
