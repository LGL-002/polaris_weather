package com.example.java_weather_system.modules.weather.convert;

import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherDataCurrentResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherDataListResponseDTO;
import com.example.java_weather_system.modules.weather.entity.WeatherData;

import java.time.OffsetDateTime;

public class WeatherDataConvert {
    /**
     * WeatherData 转换器
     * 负责将 API 响应转换为实体
     */
    public static WeatherData ToEntity(WeatherDataCurrentResponseDTO weatherData,Long regionId) {
        return WeatherData.builder()
                .regionId(regionId)
                .conditionText(weatherData.getCondition().getText())
                .conditionCode(weatherData.getCondition().getCode())
                .temperature(weatherData.getTemperature().getValue())
                .feelsLike(weatherData.getFeelsLike().getValue())
                .humidity(weatherData.getHumidity())
                .windDirection(weatherData.getWind().getDirection().getCompass())
                .windSpeed(weatherData.getWind().getSpeed().getValue())
                .windScale(weatherData.getWind().getScale())
                .windGust(weatherData.getWindGust().getValue())
                .precipitation(weatherData.getPrecipitation().getAmount().getValue())
                .precipIntensity(weatherData.getPrecipitation().getIntensity().getValue())
                .precipType(weatherData.getPrecipitation().getType())
                .pressure(weatherData.getPressure().getValue())
                .visibility(weatherData.getVisibility().getValue())
                .dewPoint(weatherData.getDewPoint().getValue())
                .cloudCover(weatherData.getCloudCover())
                .uvIndex(weatherData.getUvIndex())
                .observedAt(OffsetDateTime.now())
                .createdAt(OffsetDateTime.now())
                .build();
    }

    //将实体转化为DTO
    public static WeatherDataListResponseDTO ToResponseDTO(WeatherData entity){
        if (entity == null) {
            return null;
        }
        return WeatherDataListResponseDTO.builder()
                .id(entity.getId())
                .regionId(entity.getRegionId())
                .conditionText(entity.getConditionText())
                .conditionCode(entity.getConditionCode())
                .temperature(entity.getTemperature())
                .feelsLike(entity.getFeelsLike())
                .humidity(entity.getHumidity())
                .windDirection(entity.getWindDirection())
                .windSpeed(entity.getWindSpeed())
                .windScale(entity.getWindScale())
                .windGust(entity.getWindGust())
                .precipitation(entity.getPrecipitation())
                .precipIntensity(entity.getPrecipIntensity())
                .precipType(entity.getPrecipType())
                .pressure(entity.getPressure())
                .visibility(entity.getVisibility())
                .dewPoint(entity.getDewPoint())
                .cloudCover(entity.getCloudCover())
                .uvIndex(entity.getUvIndex())
                .observedAt(entity.getObservedAt())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
