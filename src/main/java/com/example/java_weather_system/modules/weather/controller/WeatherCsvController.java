package com.example.java_weather_system.modules.weather.controller;

import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherCsvUploadCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherCsvUploadResponseDTO;
import com.example.java_weather_system.modules.weather.service.WeatherCsvUploadService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 气象数据 CSV 导入接口。
 */
@RestController
@RequestMapping("/weather/csv")
public class WeatherCsvController {

    @Resource
    private WeatherCsvUploadService weatherCsvUploadService;

    @PostMapping("/upload")
    @PreAuthorize("hasRole('admin')")
    public Result<WeatherCsvUploadResponseDTO> upload(
            @RequestParam("file") MultipartFile file,
            @Valid @ModelAttribute WeatherCsvUploadCommandDTO cmd) {
        return Result.success(weatherCsvUploadService.upload(file, cmd));
    }
}
