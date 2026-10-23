package com.example.java_weather_system.modules.weather.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.java_weather_system.modules.weather.entity.WeatherForecast;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

public interface WeatherForecastMapper extends BaseMapper<WeatherForecast> {
    /**
     * UPSERT：插入或更新天气预报。
     *
     * <p>基于唯一约束 {@code uk_forecast_region_date (region_id, forecast_date)}：
     * <ul>
     *     <li>记录不存在 → INSERT</li>
     *     <li>记录已存在 → UPDATE（用新值覆盖旧值）</li>
     * </ul>
     *
     * <p><b>为什么用 UPSERT 而不是"先删后插"？</b>
     * <ul>
     *     <li>原子操作，无窗口期，并发安全</li>
     *     <li>一次 SQL，性能更好</li>
     *     <li>不会出现"删了但插失败导致数据丢失"的情况</li>
     * </ul>
     *
     * <p><b>EXCLUDED 是什么？</b>
     * PostgreSQL 在 {@code ON CONFLICT DO UPDATE} 中，用 {@code EXCLUDED}
     * 引用"本次要插入但被拒绝的那一行"的值。
     */
    @Insert("""
    INSERT INTO weather_forecast (
        region_id, forecast_date,
        forecast_start_time, forecast_end_time,
        temp_max, temp_min, temp_avg, uv_index_max,
        sunrise, sunset, moonrise, moonset, moon_phase,
        daytime_start, daytime_end,
        daytime_condition_text, daytime_condition_code,
        daytime_temp_max, daytime_temp_min,
        daytime_wind_degree, daytime_wind_compass,
        daytime_wind_speed, daytime_wind_scale, daytime_wind_gust_max,
        daytime_precip_amount, daytime_precip_probability,
        daytime_precip_type, daytime_cloud_cover, daytime_humidity,
        nighttime_start, nighttime_end,
        nighttime_condition_text, nighttime_condition_code,
        nighttime_temp_max, nighttime_temp_min,
        nighttime_wind_degree, nighttime_wind_compass,
        nighttime_wind_speed, nighttime_wind_scale, nighttime_wind_gust_max,
        nighttime_precip_amount, nighttime_precip_probability,
        nighttime_precip_type, nighttime_cloud_cover, nighttime_humidity,
        created_at, updated_at
    ) VALUES (
        #{entity.regionId}, #{entity.forecastDate},
        #{entity.forecastStartTime}, #{entity.forecastEndTime},
        #{entity.tempMax}, #{entity.tempMin}, #{entity.tempAvg}, #{entity.uvIndexMax},
        #{entity.sunrise}, #{entity.sunset}, #{entity.moonrise}, #{entity.moonset}, #{entity.moonPhase},
        #{entity.daytimeStart}, #{entity.daytimeEnd},
        #{entity.daytimeConditionText}, #{entity.daytimeConditionCode},
        #{entity.daytimeTempMax}, #{entity.daytimeTempMin},
        #{entity.daytimeWindDegree}, #{entity.daytimeWindCompass},
        #{entity.daytimeWindSpeed}, #{entity.daytimeWindScale}, #{entity.daytimeWindGustMax},
        #{entity.daytimePrecipAmount}, #{entity.daytimePrecipProbability},
        #{entity.daytimePrecipType}, #{entity.daytimeCloudCover}, #{entity.daytimeHumidity},
        #{entity.nighttimeStart}, #{entity.nighttimeEnd},
        #{entity.nighttimeConditionText}, #{entity.nighttimeConditionCode},
        #{entity.nighttimeTempMax}, #{entity.nighttimeTempMin},
        #{entity.nighttimeWindDegree}, #{entity.nighttimeWindCompass},
        #{entity.nighttimeWindSpeed}, #{entity.nighttimeWindScale}, #{entity.nighttimeWindGustMax},
        #{entity.nighttimePrecipAmount}, #{entity.nighttimePrecipProbability},
        #{entity.nighttimePrecipType}, #{entity.nighttimeCloudCover}, #{entity.nighttimeHumidity},
        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
    )
    ON CONFLICT (region_id, forecast_date)
    DO UPDATE SET
        forecast_start_time = EXCLUDED.forecast_start_time,
        forecast_end_time = EXCLUDED.forecast_end_time,
        temp_max = EXCLUDED.temp_max,
        temp_min = EXCLUDED.temp_min,
        temp_avg = EXCLUDED.temp_avg,
        uv_index_max = EXCLUDED.uv_index_max,
        sunrise = EXCLUDED.sunrise,
        sunset = EXCLUDED.sunset,
        moonrise = EXCLUDED.moonrise,
        moonset = EXCLUDED.moonset,
        moon_phase = EXCLUDED.moon_phase,
        daytime_start = EXCLUDED.daytime_start,
        daytime_end = EXCLUDED.daytime_end,
        daytime_condition_text = EXCLUDED.daytime_condition_text,
        daytime_condition_code = EXCLUDED.daytime_condition_code,
        daytime_temp_max = EXCLUDED.daytime_temp_max,
        daytime_temp_min = EXCLUDED.daytime_temp_min,
        daytime_wind_degree = EXCLUDED.daytime_wind_degree,
        daytime_wind_compass = EXCLUDED.daytime_wind_compass,
        daytime_wind_speed = EXCLUDED.daytime_wind_speed,
        daytime_wind_scale = EXCLUDED.daytime_wind_scale,
        daytime_wind_gust_max = EXCLUDED.daytime_wind_gust_max,
        daytime_precip_amount = EXCLUDED.daytime_precip_amount,
        daytime_precip_probability = EXCLUDED.daytime_precip_probability,
        daytime_precip_type = EXCLUDED.daytime_precip_type,
        daytime_cloud_cover = EXCLUDED.daytime_cloud_cover,
        daytime_humidity = EXCLUDED.daytime_humidity,
        nighttime_start = EXCLUDED.nighttime_start,
        nighttime_end = EXCLUDED.nighttime_end,
        nighttime_condition_text = EXCLUDED.nighttime_condition_text,
        nighttime_condition_code = EXCLUDED.nighttime_condition_code,
        nighttime_temp_max = EXCLUDED.nighttime_temp_max,
        nighttime_temp_min = EXCLUDED.nighttime_temp_min,
        nighttime_wind_degree = EXCLUDED.nighttime_wind_degree,
        nighttime_wind_compass = EXCLUDED.nighttime_wind_compass,
        nighttime_wind_speed = EXCLUDED.nighttime_wind_speed,
        nighttime_wind_scale = EXCLUDED.nighttime_wind_scale,
        nighttime_wind_gust_max = EXCLUDED.nighttime_wind_gust_max,
        nighttime_precip_amount = EXCLUDED.nighttime_precip_amount,
        nighttime_precip_probability = EXCLUDED.nighttime_precip_probability,
        nighttime_precip_type = EXCLUDED.nighttime_precip_type,
        nighttime_cloud_cover = EXCLUDED.nighttime_cloud_cover,
        nighttime_humidity = EXCLUDED.nighttime_humidity,
        updated_at = CURRENT_TIMESTAMP
""")
    int upsert(@Param("entity") WeatherForecast entity);
}
