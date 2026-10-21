package com.example.java_weather_system.modules.stats.DTO.response;

import lombok.Builder;
import lombok.Data;

/**
 * 区域覆盖情况。
 */
@Data
@Builder
public class RegionCoverageDTO {

    private int totalRegions;

    /** 有边界的区域数 */
    private int withBoundary;

    /** 有天气数据（近 7 天）的区域数 */
    private int withWeather;

    /** 有已发布栅格的区域数 */
    private int withRaster;

    /** 覆盖率（0~1） */
    private double boundaryCoverage;
    private double weatherCoverage;
    private double rasterCoverage;
}