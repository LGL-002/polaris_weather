package com.example.java_weather_system.modules.region.DTO.command;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegionCreateCommandDTO {
    @NotBlank(message = "地区名不能为空")
    private String name;
}
