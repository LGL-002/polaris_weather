package com.example.java_weather_system.modules.boundary.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor          // ← 关键，让 MyBatis 有无参构造可用
@AllArgsConstructor         // ← @Builder 需要它
@TableName("admin_boundaries")
public class AdminBoundary {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("region_id")
    private Long regionId;

    private String name;

    @TableField("geojson_file_path")
    private String geoJsonFilePath;

    private String level;

    @TableField("created_at")
    private OffsetDateTime createdAt;

    @TableField("file_hash")
    private String fileHash;

    @TableField("min_lon")
    private BigDecimal minLon;
    @TableField("max_lon")
    private BigDecimal maxLon;
    @TableField("min_lat")
    private BigDecimal minLat;
    @TableField("max_lat")
    private BigDecimal maxLat;
    @TableField("feature_count")
    private Integer featureCount;

    // 几何列不直接映射到实体，用 SQL 写入
    // 如果非要映射，需要自定义 TypeHandler
    @TableField(exist = false)
    private String geom;
}
