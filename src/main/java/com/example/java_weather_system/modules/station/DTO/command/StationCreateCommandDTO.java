package com.example.java_weather_system.modules.station.DTO.command;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StationCreateCommandDTO {

    @NotBlank(message = "名称不能为空")
    private String name;

    private String stationCode;

    @NotNull(message = "区域ID不能为空")
    private Long regionId;

    @NotNull(message = "经度不能为空")
    @DecimalMin(value = "-180", message = "经度不能小于 -180")
    @DecimalMax(value = "180",  message = "经度不能大于 180")
    private Double longitude;

    @NotNull(message = "纬度不能为空")
    @DecimalMin(value = "-90", message = "纬度不能小于 -90")
    @DecimalMax(value = "90",  message = "纬度不能大于 90")
    private Double latitude;

    private String provider;
    private String qweatherLocationId;
    private Boolean isActive = true;
}
