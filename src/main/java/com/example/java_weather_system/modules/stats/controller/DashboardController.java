package com.example.java_weather_system.modules.stats.controller;

import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.stats.DTO.response.DashboardOverviewDTO;
import com.example.java_weather_system.modules.stats.service.StatsService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页看板接口。
 */
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    @Resource
    private StatsService statsService;

    /**
     * 一屏看板汇总。
     *
     * <p>包含：当前天气快照 + 24h 趋势 + 预警统计 + 区域覆盖 + 采集点。
     * <p><b>加缓存</b>（5 分钟），避免每次刷新都跑一堆聚合 SQL。
     */
    @GetMapping("/overview")
    public Result<DashboardOverviewDTO> getOverview() {
        return Result.success(statsService.getDashboardOverview());
    }
}
