package com.example.java_weather_system.modules.raster.DTO.response;

import lombok.Builder;
import lombok.Data;

/**
 * 栅格上传结果。
 */
@Data
@Builder
public class RasterUploadResponseDTO {
    private Long id;
    private String name;
    private String dataType;
    private String layerName;
    private String wmsUrl;
    private String status;
    private Double minLon;
    private Double minLat;
    private Double maxLon;
    private Double maxLat;
}
