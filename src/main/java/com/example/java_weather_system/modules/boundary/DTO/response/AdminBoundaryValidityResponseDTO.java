package com.example.java_weather_system.modules.boundary.DTO.response;

import lombok.Builder;
import lombok.Data;

/**
 * 几何有效性校验结果。
 */
@Data
@Builder
public class AdminBoundaryValidityResponseDTO {

    private Long id;
    private String name;

    /** 是否有效（ST_IsValid） */
    private Boolean valid;

    /** 原始原因（ST_IsValidReason 的输出，如 "Valid Geometry"） */
    private String reason;

    /** 中文友好提示 */
    private String message;

    /** 几何类型（ST_GeometryType，如 "ST_MultiPolygon"） */
    private String geomType;

    /** 要素数量（上传时统计） */
    private Integer featureCount;

    /** bbox [minLon, minLat, maxLon, maxLat] */
    private double[] bbox;
}
