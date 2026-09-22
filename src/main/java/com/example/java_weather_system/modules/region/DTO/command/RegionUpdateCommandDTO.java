package com.example.java_weather_system.modules.region.DTO.command;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegionUpdateCommandDTO {
    @NotBlank(message = "行政区划代码不能为空")
    private String code;
    private String name;
    private String regionType;
    private String lat;
    private String lon;
    private String elevation;
    private String landType;
}
