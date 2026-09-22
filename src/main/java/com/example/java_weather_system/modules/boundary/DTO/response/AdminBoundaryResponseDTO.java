package com.example.java_weather_system.modules.boundary.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@Builder
public class AdminBoundaryResponseDTO {
    private Long id;
    private Long regionId;
    private String name;
    private String regionName;
    private String filePath;
    private String level;
    private String fileHash;
    private double[] bbox;
    private Integer featureCount;
    private OffsetDateTime createdAt;
}
