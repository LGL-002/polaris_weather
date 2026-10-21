package com.example.java_weather_system.modules.stats.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 预警统计响应。
 */
@Data
@Builder
public class AlertSummaryDTO {

    private long total;
    private long unresolved;

    /** 按级别统计：{"红色": 2, "橙色": 15, "黄色": 25} */
    private Map<String, Long> byLevel;

    /** 触发最多的 Top N 区域 */
    private List<RegionCount> topRegions;

    @Data
    @Builder
    public static class RegionCount {
        private Long regionId;
        private String regionName;
        private long count;
    }
}
