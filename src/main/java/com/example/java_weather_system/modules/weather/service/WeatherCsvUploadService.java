package com.example.java_weather_system.modules.weather.service;

import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherCsvUploadCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherCsvUploadResponseDTO;
import org.springframework.web.multipart.MultipartFile;

public interface WeatherCsvUploadService {
    WeatherCsvUploadResponseDTO upload(MultipartFile file, WeatherCsvUploadCommandDTO cmd);
}
