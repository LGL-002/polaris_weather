package com.example.java_weather_system.modules.region.DTO.command;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegionSearchCommandDTO {
    @NotBlank(message = "城市名不能为空")
    private String name;

    public RegionSearchCommandDTO(RegionCreateCommandDTO commandDTO) {
        this.name = commandDTO.getName();
    }
}
