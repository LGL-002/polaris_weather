package com.example.java_weather_system.modules.layer.convert;

import com.example.java_weather_system.modules.layer.DTO.response.LayerMetadataResponseDTO;
import com.example.java_weather_system.modules.layer.entity.LayerMetadata;

import java.math.BigDecimal;

/**
 * 图层元数据转换器。
 */
public class LayerMetadataConvert {

    private LayerMetadataConvert() {
        // 工具类，禁止实例化
    }

    /**
     * Entity → Response DTO。
     */
    public static LayerMetadataResponseDTO toResponseDTO(LayerMetadata e) {
        if (e == null) return null;

        return LayerMetadataResponseDTO.builder()
                .layerKey(e.getLayerKey())
                .displayName(e.getDisplayName())
                .description(e.getDescription())
                .category(e.getCategory())
                .layerType(e.getLayerType())
                .sourceType(e.getSourceType())
                .workspace(e.getWorkspace())
                .layerName(e.getLayerName())
                .wmsUrl(e.getWmsUrl())
                .geojsonUrl(e.getGeojsonUrl())
                .tileUrl(e.getTileUrl())
                .bbox(toBbox(e))
                .minZoom(e.getMinZoom())
                .maxZoom(e.getMaxZoom())
                .displayOrder(e.getDisplayOrder())
                .defaultOpacity(toDouble(e.getDefaultOpacity()))
                .defaultVisible(e.getDefaultVisible())
                .styleConfig(e.getStyleConfig())
                .regionId(e.getRegionId())
                .build();
    }

    /**
     * 从 4 个 DECIMAL 拼成 double[]，任一为 null 则返回 null。
     */
    private static double[] toBbox(LayerMetadata e) {
        if (e == null
                || e.getMinLon() == null || e.getMinLat() == null
                || e.getMaxLon() == null || e.getMaxLat() == null) {
            return null;
        }
        return new double[]{
                e.getMinLon().doubleValue(),
                e.getMinLat().doubleValue(),
                e.getMaxLon().doubleValue(),
                e.getMaxLat().doubleValue()
        };
    }

    private static Double toDouble(BigDecimal value) {
        return value == null ? null : value.doubleValue();
    }
}
