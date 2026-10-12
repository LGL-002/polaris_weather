package com.example.java_weather_system.modules.layer.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

/**
 * 图层元数据实体。
 *
 * <p><b>关键设计</b>：{@code autoResultMap = true} 必须开启，
 * 否则 {@code styleConfig} 的 JSONB TypeHandler 在查询时不会生效。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "layer_metadata", autoResultMap = true)
public class LayerMetadata {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 唯一标识，格式 {workspace}:{layerName} */
    private String layerKey;

    private String displayName;
    private String description;
    private String category;

    /** vector / raster / tile */
    private String layerType;

    /** postgis / geoserver / tianditu / xyz */
    private String sourceType;

    // ---------- GeoServer 相关 ----------
    private String workspace;
    private String layerName;
    private String wmsUrl;

    // ---------- Spring Boot 相关 ----------
    private String geojsonUrl;

    // ---------- 瓦片相关 ----------
    private String tileUrl;

    // ---------- 空间范围 ----------
    private BigDecimal minLon;
    private BigDecimal minLat;
    private BigDecimal maxLon;
    private BigDecimal maxLat;

    // ---------- 显示配置 ----------
    private Integer minZoom;
    private Integer maxZoom;
    private Integer displayOrder;
    private BigDecimal defaultOpacity;
    private Boolean defaultVisible;

    /**
     * 前端样式配置（JSONB）。
     *
     * <p>{@link JacksonTypeHandler} 让 MyBatis-Plus 自动完成
     * Java Map ↔ PostgreSQL JSONB 的转换，不需要手写 TypeHandler。
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> styleConfig;

    // ---------- 业务关联 ----------
    private Long regionId;

    // ---------- 审计 ----------
    private Long createdBy;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private Boolean isDeleted;
    private OffsetDateTime deletedAt;
}
