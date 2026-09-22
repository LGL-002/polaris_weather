package com.example.java_weather_system.modules.boundary.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@Builder
public class AdminBoundaryDetailResponseDTO {
    private Long id;

    private Long regionId;

    private String regionName;

    private String name;

    /** 行政层级：province / city / district */
    private String level;

    /** 磁盘上的存储路径 */
    private String filePath;

    /** 外接矩形 [minLon, minLat, maxLon, maxLat] */
    private double[] bbox;

    /** 要素数量 */
    private Integer featureCount;

    /** ★ 完整 GeoJSON 文本（原始 FeatureCollection，保留 properties） */
    private String geojson;

    private OffsetDateTime createdAt;
}
