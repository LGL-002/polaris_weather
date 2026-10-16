package com.example.java_weather_system.modules.station.DTO.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StationUpdateCommandDTO {

    @NotBlank(message = "名称不能为空")
    private String name;

    private String stationCode;

    @NotNull(message = "区域ID不能为空")
    private Long regionId;

    private String provider;
    private String qweatherLocationId;
    private Boolean isActive;
}
