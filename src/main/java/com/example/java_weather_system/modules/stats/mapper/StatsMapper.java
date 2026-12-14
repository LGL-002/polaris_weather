package com.example.java_weather_system.modules.stats.mapper;

import com.example.java_weather_system.modules.stats.DTO.response.WeatherTrendDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * 统计查询 Mapper。
 *
 * <p><b>安全说明</b>：{@code ${metricColumn}} 和 {@code ${statType}} 使用字符串插值，
 * 有 SQL 注入风险。**调用方必须先做白名单校验**（见 Service 层）。
 * 这是 MyBatis 处理动态列名/函数参数的标准做法。
 */
@Mapper
public interface StatsMapper {

    // ==========================================================
    // 1. 天气趋势
    // ==========================================================

    /**
     * 天气趋势聚合。
     *
     * <p>{@code DATE_TRUNC('hour', observed_at)} 按小时对齐，
     * 例：13:45:30 → 13:00:00。
     *
     * @param metricColumn 已白名单校验的列名（temperature/humidity/wind_speed/precipitation）
     * @param statType     已白名单校验的粒度（hour/day/week/month，小写）
     */
    @Select("""
        <script>
        SELECT
            DATE_TRUNC('${statType}', observed_at) AS bucket,
            AVG(${metricColumn})                     AS avg_val,
            MAX(${metricColumn})                     AS max_val,
            MIN(${metricColumn})                     AS min_val,
            COUNT(*)                                 AS cnt
        FROM weather_data
        WHERE observed_at &gt;= #{from}
          AND observed_at &lt;= #{to}
          AND ${metricColumn} IS NOT NULL
        <if test="regionId != null">
            AND region_id = #{regionId}
        </if>
        GROUP BY bucket
        ORDER BY bucket ASC
        </script>
    """)
    List<WeatherTrendDTO.TrendPoint> queryWeatherTrend(
            @Param("regionId") Long regionId,
            @Param("metricColumn") String metricColumn,
            @Param("statType") String statType,
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    // ==========================================================
    // 2. 当前快照（看板用）
    // ==========================================================

    /**
     * 指定时间窗内的天气快照（平均/最高/最低/湿度/数据量）。
     *
     * <p>返回 Map：avg_temp / max_temp / min_temp / avg_humidity / data_count。
     */
    @Select("""
        <script>
        SELECT
            AVG(temperature)  AS avg_temp,
            MAX(temperature)  AS max_temp,
            MIN(temperature)  AS min_temp,
            AVG(humidity)     AS avg_humidity,
            COUNT(*)          AS data_count
        FROM weather_data
        WHERE observed_at &gt;= #{from}
          AND observed_at &lt;= #{to}
        <if test="regionId != null">
            AND region_id = #{regionId}
        </if>
        </script>
    """)
    Map<String, Object> getWeatherSnapshot(
            @Param("regionId") Long regionId,
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to);

    // ==========================================================
    // 3. 预警统计
    // ==========================================================

    /**
     * 预警总数和未处理数（一次查询，用 FILTER 过滤）。
     *
     * <p>未处理按四态状态机的唯一活跃态 {@code PENDING} 统计；
     * 旧列 {@code is_resolved} 已不再写入，不能再用它判断。
     */
    @Select("""
        SELECT
            COUNT(*)                                  AS total,
            COUNT(*) FILTER (WHERE status = 'PENDING') AS unresolved
        FROM alert_records
        WHERE created_at BETWEEN #{from} AND #{to}
    """)
    Map<String, Object> countAlerts(@Param("from") OffsetDateTime from,
                                    @Param("to") OffsetDateTime to);

    /**
     * 按预警级别统计。
     */
    @Select("""
        SELECT ar.alert_level AS level, COUNT(*) AS cnt
        FROM alert_records a
        JOIN alert_rules ar ON a.alert_rule_id = ar.id
        WHERE a.created_at BETWEEN #{from} AND #{to}
        GROUP BY ar.alert_level
        ORDER BY cnt DESC
    """)
    List<Map<String, Object>> countAlertsByLevel(@Param("from") OffsetDateTime from,
                                                 @Param("to") OffsetDateTime to);

    /**
     * 触发预警最多的 Top N 区域。
     */
    @Select("""
        SELECT a.region_id AS region_id,
               r.name      AS region_name,
               COUNT(*)    AS cnt
        FROM alert_records a
        JOIN regions r ON a.region_id = r.id
        WHERE a.created_at BETWEEN #{from} AND #{to}
        GROUP BY a.region_id, r.name
        ORDER BY cnt DESC
        LIMIT #{limit}
    """)
    List<Map<String, Object>> topAlertRegions(@Param("from") OffsetDateTime from,
                                              @Param("to") OffsetDateTime to,
                                              @Param("limit") int limit);

    // ==========================================================
    // 4. 区域覆盖
    // ==========================================================

    /**
     * 区域覆盖情况（一次查询，多个子查询）。
     */
    @Select("""
        SELECT
            (SELECT COUNT(*) FROM regions WHERE is_deleted = false) AS total_regions,
            (SELECT COUNT(DISTINCT b.region_id)
             FROM admin_boundaries b
             JOIN regions r ON b.region_id = r.id
             WHERE r.is_deleted = false)                            AS with_boundary,
            (SELECT COUNT(DISTINCT region_id)
             FROM weather_data
             WHERE observed_at >= NOW() - INTERVAL '7 days')        AS with_weather,
            (SELECT COUNT(DISTINCT region_id)
             FROM raster_data
             WHERE status = 'PUBLISHED' AND is_deleted = false)      AS with_raster
    """)
    Map<String, Object> getRegionCoverage();

    // ==========================================================
    // 5. 采集点统计
    // ==========================================================

    @Select("""
        SELECT
            COUNT(*)                                    AS total,
            COUNT(*) FILTER (WHERE is_active = true)    AS active
        FROM stations
        WHERE is_deleted = false
    """)
    Map<String, Object> countStations();
}
