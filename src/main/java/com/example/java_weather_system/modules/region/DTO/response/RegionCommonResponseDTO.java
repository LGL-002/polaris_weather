package com.example.java_weather_system.modules.region.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@Builder
public class RegionCommonResponseDTO {
    private Long regionId;
    private String name;
    private String code;
    private String regionType;
    private BigDecimal lat;
    private BigDecimal lon;
    private BigDecimal elevation;
    private String landType;
    private Long creatorId;
    private OffsetDateTime createAt;
}
