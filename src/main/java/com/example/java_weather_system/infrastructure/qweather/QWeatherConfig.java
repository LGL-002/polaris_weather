package com.example.java_weather_system.infrastructure.qweather;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "qweather")
public class QWeatherConfig {
    private String key;
    private String geoHost;
    private String cityLookup;
    private String weatherForecast;
    private String weatherData;
}