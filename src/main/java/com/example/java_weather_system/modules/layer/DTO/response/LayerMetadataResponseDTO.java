package com.example.java_weather_system.modules.layer.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * 图层元数据响应。
 *
 * <p>前端根据 {@code layerType} + {@code sourceType} 决定如何渲染。
 */
@Data
@Builder
public class LayerMetadataResponseDTO {

    private String layerKey;
    private String displayName;
    private String description;
    private String category;

    /** vector / raster / tile */
    private String layerType;

    /** postgis / geoserver / tianditu / xyz */
    private String sourceType;

    /** sourceType=geoserver 时有值 */
    private String workspace;
    private String layerName;
    private String wmsUrl;

    /** sourceType=postgis 时有值 */
    private String geojsonUrl;

    /** sourceType=tianditu/xyz 时有值 */
    private String tileUrl;

    /** [minLon, minLat, maxLon, maxLat]，任一为空则整体为 null */
    private double[] bbox;

    private Integer minZoom;
    private Integer maxZoom;
    private Integer displayOrder;
    private Double defaultOpacity;
    private Boolean defaultVisible;

    /** 前端样式，可能为 null */
    private Map<String, Object> styleConfig;

    private Long regionId;
}
