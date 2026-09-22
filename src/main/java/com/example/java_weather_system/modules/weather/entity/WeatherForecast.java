package com.example.java_weather_system.modules.weather.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("weather_forecast")
public class WeatherForecast {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("region_id")
    private Long regionId;

    @TableField("forecast_date")
    private LocalDate forecastDate;

    @TableField("forecast_start_time")
    private OffsetDateTime forecastStartTime;

    @TableField("forecast_end_time")
    private OffsetDateTime forecastEndTime;

    // ========== 整日汇总 ==========
    @TableField("temp_max")
    private BigDecimal tempMax;

    @TableField("temp_min")
    private BigDecimal tempMin;

    @TableField("temp_avg")
    private BigDecimal tempAvg;

    @TableField("uv_index_max")
    private Integer uvIndexMax;

    // ========== 天文数据 ==========
    private OffsetDateTime sunrise;
    private OffsetDateTime sunset;
    private OffsetDateTime moonrise;
    private OffsetDateTime moonset;

    @TableField("moon_phase")
    private String moonPhase;

    // ========== 白天预报 ==========
    @TableField("daytime_start")
    private OffsetDateTime daytimeStart;

    @TableField("daytime_end")
    private OffsetDateTime daytimeEnd;

    @TableField("daytime_condition_text")
    private String daytimeConditionText;

    @TableField("daytime_condition_code")
    private String daytimeConditionCode;

    @TableField("daytime_temp_max")
    private BigDecimal daytimeTempMax;

    @TableField("daytime_temp_min")
    private BigDecimal daytimeTempMin;

    @TableField("daytime_wind_degree")
    private Integer daytimeWindDegree;

    @TableField("daytime_wind_compass")
    private String daytimeWindCompass;

    @TableField("daytime_wind_speed")
    private BigDecimal daytimeWindSpeed;

    @TableField("daytime_wind_scale")
    private Integer daytimeWindScale;

    @TableField("daytime_wind_gust_max")
    private BigDecimal daytimeWindGustMax;

    @TableField("daytime_precip_amount")
    private BigDecimal daytimePrecipAmount;

    @TableField("daytime_precip_probability")
    private BigDecimal daytimePrecipProbability;

    @TableField("daytime_precip_type")
    private String daytimePrecipType;

    @TableField("daytime_cloud_cover")
    private BigDecimal daytimeCloudCover;

    @TableField("daytime_humidity")
    private BigDecimal daytimeHumidity;

    // ========== 夜间预报 ==========
    @TableField("nighttime_start")
    private OffsetDateTime nighttimeStart;

    @TableField("nighttime_end")
    private OffsetDateTime nighttimeEnd;

    @TableField("nighttime_condition_text")
    private String nighttimeConditionText;

    @TableField("nighttime_condition_code")
    private String nighttimeConditionCode;

    @TableField("nighttime_temp_max")
    private BigDecimal nighttimeTempMax;

    @TableField("nighttime_temp_min")
    private BigDecimal nighttimeTempMin;

    @TableField("nighttime_wind_degree")
    private Integer nighttimeWindDegree;

    @TableField("nighttime_wind_compass")
    private String nighttimeWindCompass;

    @TableField("nighttime_wind_speed")
    private BigDecimal nighttimeWindSpeed;

    @TableField("nighttime_wind_scale")
    private Integer nighttimeWindScale;

    @TableField("nighttime_wind_gust_max")
    private BigDecimal nighttimeWindGustMax;

    @TableField("nighttime_precip_amount")
    private BigDecimal nighttimePrecipAmount;

    @TableField("nighttime_precip_probability")
    private BigDecimal nighttimePrecipProbability;

    @TableField("nighttime_precip_type")
    private String nighttimePrecipType;

    @TableField("nighttime_cloud_cover")
    private BigDecimal nighttimeCloudCover;

    @TableField("nighttime_humidity")
    private BigDecimal nighttimeHumidity;

    // ========== 系统字段 ==========
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
}
