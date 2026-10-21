package com.example.java_weather_system.modules.stats.controller;

import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.stats.DTO.command.WeatherTrendQueryCommandDTO;
import com.example.java_weather_system.modules.stats.DTO.response.AlertSummaryDTO;
import com.example.java_weather_system.modules.stats.DTO.response.RegionCoverageDTO;
import com.example.java_weather_system.modules.stats.DTO.response.WeatherTrendDTO;
import com.example.java_weather_system.modules.stats.service.StatsService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据统计接口。
 */
@RestController
@RequestMapping("/stats")
public class StatsController {

    @Resource
    private StatsService statsService;

    /**
     * 天气趋势。
     *
     * <pre>
     * GET /stats/weather/trend?metric=temperature&statType=DAY&from=...&to=...
     * </pre>
     */
    @GetMapping("/weather/trend")
    public Result<WeatherTrendDTO> getWeatherTrend(
            @Valid @ModelAttribute WeatherTrendQueryCommandDTO cmd) {
        return Result.success(statsService.getWeatherTrend(cmd));
    }

    /**
     * 预警统计。
     *
     * @param days 统计天数，默认 7
     */
    @GetMapping("/alerts/summary")
    public Result<AlertSummaryDTO> getAlertSummary(
            @RequestParam(defaultValue = "7") int days) {
        if (days < 1 || days > 90) {
            days = 7;
        }
        return Result.success(statsService.getAlertSummary(days));
    }

    /**
     * 区域覆盖情况。
     */
    @GetMapping("/regions/coverage")
    public Result<RegionCoverageDTO> getRegionCoverage() {
        return Result.success(statsService.getRegionCoverage());
    }
}
