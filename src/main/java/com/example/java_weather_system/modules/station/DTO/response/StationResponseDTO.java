package com.example.java_weather_system.modules.station.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@Builder
public class StationResponseDTO {
    private Long id;
    private String name;
    private String stationCode;
    private Long regionId;
    private String regionName;      // 补出来的
    private Double longitude;
    private Double latitude;
    private String provider;
    private String qweatherLocationId;
    private Boolean isActive;
    private OffsetDateTime createdAt;
}
