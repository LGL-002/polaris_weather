package com.example.java_weather_system.modules.weather.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.java_weather_system.modules.weather.entity.WeatherData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface WeatherDataMapper extends BaseMapper<WeatherData> {
    /**
     * 按日统计气象数据；startDate/endDate 为 null 时表示不限（查询全部历史）。
     */
    @Select("""
        <script>
        SELECT
            DATE(observed_at) AS date,
            AVG(temperature) AS avg_temperature,
            MAX(temperature) AS max_temperature,
            MIN(temperature) AS min_temperature,
            AVG(humidity) AS avg_humidity,
            AVG(wind_speed) AS avg_wind_speed,
            SUM(precipitation) AS total_precipitation,
            COUNT(*) AS "dataCount"
        FROM weather_data
        WHERE region_id = #{regionId}
            <if test="startDate != null">AND observed_at &gt;= #{startDate}::timestamp</if>
            <if test="endDate != null">AND observed_at &lt; #{endDate}::timestamp + INTERVAL '1 day'</if>
            AND temperature IS NOT NULL
        GROUP BY DATE(observed_at)
        ORDER BY date
        </script>
    """)
    List<Map<String, Object>> getDailyStatistics(
            @Param("regionId") Long regionId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    /**
     * 按月统计气象数据；startDate/endDate 为 null 时表示不限（查询全部历史）。
     */
    @Select("""
        <script>
        SELECT
            EXTRACT(YEAR FROM observed_at) AS year,
            EXTRACT(MONTH FROM observed_at) AS month,
            AVG(temperature) AS avg_temperature,
            MAX(temperature) AS max_temperature,
            MIN(temperature) AS min_temperature,
            AVG(humidity) AS avg_humidity,
            AVG(wind_speed) AS avg_wind_speed,
            SUM(precipitation) AS total_precipitation,
            COUNT(*) AS "dataCount"
        FROM weather_data
        WHERE region_id = #{regionId}
            <if test="startDate != null">AND observed_at &gt;= #{startDate}::timestamp</if>
            <if test="endDate != null">AND observed_at &lt; #{endDate}::timestamp + INTERVAL '1 day'</if>
            AND temperature IS NOT NULL
        GROUP BY EXTRACT(YEAR FROM observed_at), EXTRACT(MONTH FROM observed_at)
        ORDER BY year, month
        </script>
    """)
    List<Map<String, Object>> getMonthlyStatistics(
            @Param("regionId") Long regionId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    /**
     * 按年统计气象数据；startDate/endDate 为 null 时表示不限（查询全部历史）。
     */
    @Select("""
        <script>
        SELECT
            EXTRACT(YEAR FROM observed_at) AS year,
            AVG(temperature) AS avg_temperature,
            MAX(temperature) AS max_temperature,
            MIN(temperature) AS min_temperature,
            AVG(humidity) AS avg_humidity,
            AVG(wind_speed) AS avg_wind_speed,
            SUM(precipitation) AS total_precipitation,
            COUNT(*) AS "dataCount"
        FROM weather_data
        WHERE region_id = #{regionId}
            <if test="startDate != null">AND observed_at &gt;= #{startDate}::timestamp</if>
            <if test="endDate != null">AND observed_at &lt; #{endDate}::timestamp + INTERVAL '1 day'</if>
            AND temperature IS NOT NULL
        GROUP BY EXTRACT(YEAR FROM observed_at)
        ORDER BY year
        </script>
    """)
    List<Map<String, Object>> getYearlyStatistics(
            @Param("regionId") Long regionId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
