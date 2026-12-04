package com.example.java_weather_system.modules.weather.controller;


import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherDataLatestCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherDataQueryCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherDataListResponseDTO;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.weather.service.WeatherDataService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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

    /**
     * 管理员手动触发一次「拉取所有区域实时天气」。
     *
     * <p>同步执行（13 个区域约 6~10 秒），返回时数据已落库，可直接刷新看板查看变化。
     * 注意：本接口只拉取天气，不触发预警检测；需要立即产生预警请再调用
     * {@code POST /api/v1/alert-records/detect}。
     */
    @PostMapping("/fetch")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> fetchNow() {
        weatherDataService.saveAllCurrentWeather();
        return Result.success();
    }
}
