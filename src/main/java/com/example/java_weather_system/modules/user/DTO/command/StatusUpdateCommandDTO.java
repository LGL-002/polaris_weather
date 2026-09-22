package com.example.java_weather_system.modules.user.DTO.command;

import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class StatusUpdateCommandDTO {
    @Pattern(regexp = "^(ACTIVE|LOCKED)$", message = "状态只能为 ACTIVE 或 LOCKED")
    private String status;
}
