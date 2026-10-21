package com.example.java_weather_system.modules.raster.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 栅格数据响应。
 */
@Data
@Builder
public class RasterDataResponseDTO {
    private Long id;
    private Long regionId;
    private String regionName;
    private String name;
    private String dataType;
    private BigDecimal resolution;

    // GeoServer
    private String layerName;
    private String wmsUrl;

    // 元数据
    private Integer width;
    private Integer height;
    private Integer bandCount;
    private String crs;
    private double[] bbox;

    private String status;
    private String errorMessage;
    private OffsetDateTime uploadTime;
}
