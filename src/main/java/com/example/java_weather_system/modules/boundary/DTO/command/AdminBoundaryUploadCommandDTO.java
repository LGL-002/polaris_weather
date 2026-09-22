package com.example.java_weather_system.modules.boundary.DTO.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminBoundaryUploadCommandDTO {
    @NotNull(message = "区域ID不能为空")
    private Long regionId;

    @NotBlank(message = "边界名称不能为空")
    private String name;

    @NotBlank(message = "层级不能为空")
    private String level;
}
