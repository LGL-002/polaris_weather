package com.example.java_weather_system.modules.stats.service;

import com.example.java_weather_system.modules.stats.DTO.command.WeatherTrendQueryCommandDTO;
import com.example.java_weather_system.modules.stats.DTO.response.AlertSummaryDTO;
import com.example.java_weather_system.modules.stats.DTO.response.DashboardOverviewDTO;
import com.example.java_weather_system.modules.stats.DTO.response.RegionCoverageDTO;
import com.example.java_weather_system.modules.stats.DTO.response.WeatherTrendDTO;

public interface StatsService {

    WeatherTrendDTO getWeatherTrend(WeatherTrendQueryCommandDTO cmd);

    AlertSummaryDTO getAlertSummary(int days);

    RegionCoverageDTO getRegionCoverage();

    DashboardOverviewDTO getDashboardOverview();
}
