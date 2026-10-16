package com.example.java_weather_system.modules.station.DTO.command;

import lombok.Data;

@Data
public class StationQueryCommandDTO {
    private Long regionId;
    private Boolean isActive;
    private String keyword;
}
