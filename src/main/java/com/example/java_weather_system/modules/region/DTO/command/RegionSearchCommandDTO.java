package com.example.java_weather_system.modules.region.DTO.command;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor    // ★ 加这个
public class RegionSearchCommandDTO {
    @NotBlank(message = "城市名不能为空")
    private String name;

    public RegionSearchCommandDTO(RegionCreateCommandDTO commandDTO) {
        this.name = commandDTO.getName();
    }
}
