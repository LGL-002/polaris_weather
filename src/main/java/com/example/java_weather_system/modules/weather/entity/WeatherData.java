package com.example.java_weather_system.modules.weather.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@Builder
@TableName("weather_data")
public class WeatherData {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("region_id")
    private Long regionId;

    /**
     * 数据来源：API / CSV / MANUAL / STATION。
     *
     * <p>API —— 和风天气定时拉取
     * <p>CSV —— 用户通过 CSV 批量导入
     * <p>MANUAL —— 管理员手工录入
     * <p>STATION —— 从采集点获取
     */
    private String dataSource;

    // 天气现象
    @TableField("condition_text")
    private String conditionText;

    @TableField("condition_code")
    private String conditionCode;

    // 温度
    private BigDecimal temperature;

    // 体感温度
    @TableField("feels_like")
    private BigDecimal feelsLike;

    // 湿度
    private BigDecimal humidity;

    // 风向（文字）
    @TableField("wind_direction")
    private String windDirection;

    // 风速
    @TableField("wind_speed")
    private BigDecimal windSpeed;

    // 风力等级
    @TableField("wind_scale")
    private Integer windScale;

    // 阵风
    @TableField("wind_gust")
    private BigDecimal windGust;

    // 降水量
    private BigDecimal precipitation;

    // 降水强度
    @TableField("precip_intensity")
    private BigDecimal precipIntensity;

    // 降水类型
    @TableField("precip_type")
    private String precipType;

    // 气压
    private BigDecimal pressure;

    // 能见度
    private Integer visibility;

    // 露点温度
    @TableField("dew_point")
    private BigDecimal dewPoint;

    // 云量
    @TableField("cloud_cover")
    private BigDecimal cloudCover;

    // 紫外线指数
    @TableField("uv_index")
    private Integer uvIndex;

    // 观测时间（API 返回的时间）
    @TableField("observed_at")
    private OffsetDateTime observedAt;

    // 入库时间
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
