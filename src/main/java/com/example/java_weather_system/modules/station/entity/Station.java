package com.example.java_weather_system.modules.station.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * 气象数据采集点。
 *
 * <p><b>注意</b>：{@code location}（PostGIS POINT）不映射为 Entity 字段。
 * 原因：MyBatis-Plus 无内置 PostGIS TypeHandler，手写 SQL 更直观。
 * 读写经纬度通过 {@link #longitude} / {@link #latitude} 两个逻辑字段，
 * 由 Mapper 的 SQL 用 {@code ST_X} / {@code ST_Y} / {@code ST_Point} 完成转换。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "stations", autoResultMap = true)
public class Station {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    /** 采集点编码（唯一，可空） */
    private String stationCode;

    private Long regionId;

    /** 和风天气 LocationID */
    private String qweatherLocationId;

    private String provider;

    /** 是否启用采集 */
    private Boolean isActive;

    /**
     * 经度。
     * <p><b>逻辑字段</b>，DB 中不存在此列，由 Mapper 的 SQL 从 {@code location} 拆出。
     */
    @TableField(exist = false)
    private Double longitude;

    /**
     * 纬度。
     * <p><b>逻辑字段</b>，DB 中不存在此列。
     */
    @TableField(exist = false)
    private Double latitude;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> metadata;

    private Boolean isDeleted;
    private OffsetDateTime deletedAt;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}
