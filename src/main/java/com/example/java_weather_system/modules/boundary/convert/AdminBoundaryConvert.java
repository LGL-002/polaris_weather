package com.example.java_weather_system.modules.boundary.convert;

import com.example.java_weather_system.modules.boundary.DTO.response.AdminBoundaryResponseDTO;
import com.example.java_weather_system.modules.boundary.entity.AdminBoundary;

public class AdminBoundaryConvert {
    // 实体转为responseDTO
    public static AdminBoundaryResponseDTO toResponseDTO(AdminBoundary adminBoundary){
        if (adminBoundary == null) return null;

        double[] bbox = toBbox(adminBoundary);

        return AdminBoundaryResponseDTO.builder()
                .id(adminBoundary.getId())
                .regionId(adminBoundary.getRegionId())
                .name(adminBoundary.getName())
                .filePath(adminBoundary.getGeoJsonFilePath())
                .level(adminBoundary.getLevel())
                .fileHash(adminBoundary.getFileHash())
                .bbox(bbox)
                .featureCount(adminBoundary.getFeatureCount())
                .createdAt(adminBoundary.getCreatedAt())
                .build();
    }

    // 实体转为bbox
    public static double[] toBbox(AdminBoundary adminBoundary){
        if (adminBoundary == null || adminBoundary.getMinLon() == null
                || adminBoundary.getMinLat() == null
                || adminBoundary.getMaxLon() == null
                || adminBoundary.getMaxLat() == null) {
            return null;
        }
        return new double[]{
                adminBoundary.getMinLon().doubleValue(),
                adminBoundary.getMinLat().doubleValue(),
                adminBoundary.getMaxLon().doubleValue(),
                adminBoundary.getMaxLat().doubleValue()
        };
    }
}
