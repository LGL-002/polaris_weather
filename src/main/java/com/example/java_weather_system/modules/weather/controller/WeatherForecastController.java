package com.example.java_weather_system.modules.weather.controller;

import com.example.java_weather_system.modules.weather.DTO.forecast.command.WeatherForecastCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.WeatherForecastResponseDTO;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.weather.service.WeatherForecastService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/weather-forecast")
public class WeatherForecastController {
    @Resource
    private WeatherForecastService weatherForecastService;
    /**
     * 获取天气预报（支持按区域查询）
     */
    @PostMapping("/forecast")
    public Result<WeatherForecastResponseDTO> getForecast(@Valid @RequestBody WeatherForecastCommandDTO commandDTO){
        WeatherForecastResponseDTO response = weatherForecastService.getForecast(commandDTO);
        return Result.success(response);
    }
}
