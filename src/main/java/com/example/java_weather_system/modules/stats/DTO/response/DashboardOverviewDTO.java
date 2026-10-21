package com.example.java_weather_system.modules.stats.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 首页看板汇总。
 */
@Data
@Builder
public class DashboardOverviewDTO {

    /** 当前天气快照 */
    private WeatherSnapshot current;

    /** 24 小时温度趋势 */
    private List<WeatherTrendDTO.TrendPoint> trend24h;

    /** 预警统计 */
    private AlertSummaryDTO alerts;

    /** 区域覆盖 */
    private RegionCoverageDTO regions;

    /** 采集点统计 */
    private StationSummary stations;

    @Data
    @Builder
    public static class WeatherSnapshot {
        private Double avgTemp;
        private Double maxTemp;
        private Double minTemp;
        private Double avgHumidity;
        private long dataCount;
    }

    @Data
    @Builder
    public static class StationSummary {
        private long total;
        private long active;
    }
}
