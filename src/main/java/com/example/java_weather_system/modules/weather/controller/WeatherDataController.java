package com.example.java_weather_system.modules.weather.controller;


import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherDataLatestCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherDataQueryCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherDataListResponseDTO;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.weather.service.WeatherDataService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/weather-data")
public class WeatherDataController {
    @Resource
    private WeatherDataService weatherDataService;

    // 按区域查询历史气象数据（分页）
    @GetMapping("/page")
    public Result<PageResponseDTO<WeatherDataListResponseDTO>> getWeatherDataPage(@Valid WeatherDataQueryCommandDTO commandDTO){
        PageResponseDTO<WeatherDataListResponseDTO> result = weatherDataService.getWeatherDataPage(commandDTO);
        return Result.success(result);
    }
    // 查询区域最新气象数据
    @GetMapping("/latest")
    public Result<WeatherDataListResponseDTO> getWeatherDataLatest(@Valid WeatherDataLatestCommandDTO commandDTO){
        WeatherDataListResponseDTO result = weatherDataService.getWeatherDataLatest(commandDTO);
        return Result.success(result);
    }
}
