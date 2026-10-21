package com.example.java_weather_system.modules.stats.service.impl;

import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.modules.stats.DTO.command.WeatherTrendQueryCommandDTO;
import com.example.java_weather_system.modules.stats.DTO.response.AlertSummaryDTO;
import com.example.java_weather_system.modules.stats.DTO.response.DashboardOverviewDTO;
import com.example.java_weather_system.modules.stats.DTO.response.RegionCoverageDTO;
import com.example.java_weather_system.modules.stats.DTO.response.WeatherTrendDTO;
import com.example.java_weather_system.modules.stats.mapper.StatsMapper;
import com.example.java_weather_system.modules.stats.service.StatsService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计服务实现。
 *
 * <p><b>安全设计</b>：所有动态列名/粒度参数在进入 Mapper 前，必须经白名单校验。
 * 因为 Mapper 用 {@code ${}} 拼接，直接透传会有 SQL 注入风险。
 */
@Slf4j
@Service
public class StatsServiceImpl implements StatsService {

    /** metric → DB 列名 + 单位 */
    private static final Map<String, String[]> METRIC_MAP = Map.of(
            "temperature",   new String[]{"temperature",   "°C"},
            "humidity",      new String[]{"humidity",      "%"},
            "wind_speed",    new String[]{"wind_speed",    "m/s"},
            "precipitation", new String[]{"precipitation", "mm"}
    );

    /** statType → DATE_TRUNC 参数 */
    private static final Map<String, String> STAT_TYPE_MAP = Map.of(
            "HOUR",  "hour",
            "DAY",   "day",
            "WEEK",  "week",
            "MONTH", "month"
    );

    @Resource
    private StatsMapper statsMapper;

    @Resource
    private RegionService regionService;

    // ==========================================================
    // 1. 天气趋势
    // ==========================================================

    @Override
    public WeatherTrendDTO getWeatherTrend(WeatherTrendQueryCommandDTO cmd) {
        // 1. 校验 metric（白名单）
        String[] metricInfo = METRIC_MAP.get(cmd.getMetric());
        if (metricInfo == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR,
                    "不支持的指标: " + cmd.getMetric());
        }
        String column = metricInfo[0];
        String unit = metricInfo[1];

        // 2. 校验 statType（白名单）
        String pgStatType = STAT_TYPE_MAP.get(cmd.getStatType());
        if (pgStatType == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR,
                    "不支持的粒度: " + cmd.getStatType());
        }

        // 3. 时间范围默认值：过去 7 天
        OffsetDateTime from = cmd.getFrom() != null
                ? cmd.getFrom()
                : OffsetDateTime.now().minusDays(7);
        OffsetDateTime to = cmd.getTo() != null
                ? cmd.getTo()
                : OffsetDateTime.now();

        if (from.isAfter(to)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "from 必须早于 to");
        }

        // 4. 查询
        List<WeatherTrendDTO.TrendPoint> points =
                statsMapper.queryWeatherTrend(cmd.getRegionId(), column, pgStatType, from, to);

        // 5. 补区域名
        String regionName = null;
        if (cmd.getRegionId() != null) {
            Region r = regionService.getRegionById(cmd.getRegionId());
            regionName = r != null ? r.getName() : null;
        }

        return WeatherTrendDTO.builder()
                .metric(cmd.getMetric())
                .unit(unit)
                .statType(cmd.getStatType())
                .regionName(regionName)
                .points(points)
                .build();
    }

    // ==========================================================
    // 2. 预警统计
    // ==========================================================

    @Override
    public AlertSummaryDTO getAlertSummary(int days) {
        OffsetDateTime to = OffsetDateTime.now();
        OffsetDateTime from = to.minusDays(days);

        // 总数 + 未处理
        Map<String, Object> counts = statsMapper.countAlerts(from, to);
        long total = toLong(counts.get("total"));
        long unresolved = toLong(counts.get("unresolved"));

        // 按级别
        Map<String, Long> byLevel = new LinkedHashMap<>();
        for (Map<String, Object> row : statsMapper.countAlertsByLevel(from, to)) {
            byLevel.put(String.valueOf(row.get("level")), toLong(row.get("cnt")));
        }

        // Top 5 区域
        List<AlertSummaryDTO.RegionCount> topRegions =
                statsMapper.topAlertRegions(from, to, 5).stream()
                        .map(row -> AlertSummaryDTO.RegionCount.builder()
                                .regionId(toLong(row.get("region_id")))
                                .regionName(String.valueOf(row.get("region_name")))
                                .count(toLong(row.get("cnt")))
                                .build())
                        .toList();

        return AlertSummaryDTO.builder()
                .total(total)
                .unresolved(unresolved)
                .byLevel(byLevel)
                .topRegions(topRegions)
                .build();
    }

    // ==========================================================
    // 3. 区域覆盖
    // ==========================================================

    @Override
    @Cacheable(value = "regionCoverage", unless = "#result == null")
    public RegionCoverageDTO getRegionCoverage() {
        Map<String, Object> m = statsMapper.getRegionCoverage();

        int total = toInt(m.get("total_regions"));
        int withBoundary = toInt(m.get("with_boundary"));
        int withWeather = toInt(m.get("with_weather"));
        int withRaster = toInt(m.get("with_raster"));

        return RegionCoverageDTO.builder()
                .totalRegions(total)
                .withBoundary(withBoundary)
                .withWeather(withWeather)
                .withRaster(withRaster)
                .boundaryCoverage(ratio(withBoundary, total))
                .weatherCoverage(ratio(withWeather, total))
                .rasterCoverage(ratio(withRaster, total))
                .build();
    }

    // ==========================================================
    // 4. 看板汇总
    // ==========================================================

    @Override
    @Cacheable(value = "dashboard", unless = "#result == null")
    public DashboardOverviewDTO getDashboardOverview() {
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime dayAgo = now.minusHours(24);
        OffsetDateTime weekAgo = now.minusDays(7);

        // 1. 当前快照（24 小时）
        Map<String, Object> snapshot =
                statsMapper.getWeatherSnapshot(null, dayAgo, now);

        DashboardOverviewDTO.WeatherSnapshot current =
                DashboardOverviewDTO.WeatherSnapshot.builder()
                        .avgTemp(toDouble(snapshot.get("avg_temp")))
                        .maxTemp(toDouble(snapshot.get("max_temp")))
                        .minTemp(toDouble(snapshot.get("min_temp")))
                        .avgHumidity(toDouble(snapshot.get("avg_humidity")))
                        .dataCount(toLong(snapshot.get("data_count")))
                        .build();

        // 2. 24 小时温度趋势（按小时）
        List<WeatherTrendDTO.TrendPoint> trend24h =
                statsMapper.queryWeatherTrend(null, "temperature", "hour", dayAgo, now);

        // 3. 预警统计（近 7 天）
        AlertSummaryDTO alerts = getAlertSummary(7);

        // 4. 区域覆盖
        RegionCoverageDTO regions = getRegionCoverage();

        // 5. 采集点
        Map<String, Object> stationCounts = statsMapper.countStations();
        DashboardOverviewDTO.StationSummary stations =
                DashboardOverviewDTO.StationSummary.builder()
                        .total(toLong(stationCounts.get("total")))
                        .active(toLong(stationCounts.get("active")))
                        .build();

        return DashboardOverviewDTO.builder()
                .current(current)
                .trend24h(trend24h)
                .alerts(alerts)
                .regions(regions)
                .stations(stations)
                .build();
    }

    // ==========================================================
    // 类型转换辅助
    // ==========================================================

    private long toLong(Object v) {
        return v instanceof Number n ? n.longValue() : 0L;
    }

    private int toInt(Object v) {
        return v instanceof Number n ? n.intValue() : 0;
    }

    private Double toDouble(Object v) {
        return v instanceof Number n ? n.doubleValue() : null;
    }

    private double ratio(int part, int total) {
        return total == 0 ? 0.0 : Math.round((double) part / total * 100.0) / 100.0;
    }
}
