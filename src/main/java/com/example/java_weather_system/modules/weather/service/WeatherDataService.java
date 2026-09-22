package com.example.java_weather_system.modules.weather.service;

import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherDataLatestCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherDataQueryCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherDataListResponseDTO;
import com.example.java_weather_system.modules.weather.entity.WeatherData;

public interface WeatherDataService {
    /**
     * 拉取并保存指定区域的实时天气
     * @param regionId 区域ID
     */
    void saveCurrentWeather(Long regionId);

    /**
     * 拉取并保存所有区域的实时天气
     */
    void saveAllCurrentWeather();

    /**
     * 分页获取天气数据
     * @param commandDTO 查询参数
     * @return 天气数据分页列表
     */
    PageResponseDTO<WeatherDataListResponseDTO> getWeatherDataPage(WeatherDataQueryCommandDTO commandDTO);

    /**
     * 获取最新天气数据
     * @param commandDTO 查询参数
     * @return 天气数据
     */
    WeatherDataListResponseDTO getWeatherDataLatest(WeatherDataLatestCommandDTO commandDTO);

    //通用方法
    //获取区域最新数据
    WeatherData getLatestWeatherData(Long regionId);
}
