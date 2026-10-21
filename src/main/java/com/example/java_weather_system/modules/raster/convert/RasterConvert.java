package com.example.java_weather_system.modules.raster.convert;

import com.example.java_weather_system.modules.raster.DTO.response.RasterDataResponseDTO;
import com.example.java_weather_system.modules.raster.DTO.response.RasterUploadResponseDTO;
import com.example.java_weather_system.modules.raster.entity.RasterData;

/**
 * 栅格数据转换器。
 */
public class RasterConvert {

    private RasterConvert() {
    }

    public static RasterUploadResponseDTO toUploadResult(RasterData e) {
        if (e == null) return null;
        return RasterUploadResponseDTO.builder()
                .id(e.getId())
                .name(e.getName())
                .dataType(e.getDataType())
                .layerName(e.getLayerName())
                .wmsUrl(e.getWmsUrl())
                .status(e.getStatus())
                .minLon(toDouble(e.getMinLon()))
                .minLat(toDouble(e.getMinLat()))
                .maxLon(toDouble(e.getMaxLon()))
                .maxLat(toDouble(e.getMaxLat()))
                .build();
    }

    public static RasterDataResponseDTO toResponseDTO(RasterData e) {
        if (e == null) return null;
        return RasterDataResponseDTO.builder()
                .id(e.getId())
                .regionId(e.getRegionId())
                .name(e.getName())
                .dataType(e.getDataType())
                .resolution(e.getResolution())
                .layerName(e.getLayerName())
                .wmsUrl(e.getWmsUrl())
                .width(e.getWidth())
                .height(e.getHeight())
                .bandCount(e.getBandCount())
                .crs(e.getCrs())
                .bbox(toBbox(e))
                .status(e.getStatus())
                .errorMessage(e.getErrorMessage())
                .uploadTime(e.getUploadTime())
                .build();
    }

    private static double[] toBbox(RasterData e) {
        if (e.getMinLon() == null || e.getMinLat() == null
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

    private static Double toDouble(java.math.BigDecimal v) {
        return v == null ? null : v.doubleValue();
    }
}
