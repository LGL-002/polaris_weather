package com.example.java_weather_system.modules.alert.convert;

import com.example.java_weather_system.modules.alert.DTO.alertRule.command.AlertRuleCreateCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRule.response.AlertRuleResponseDTO;
import com.example.java_weather_system.modules.alert.entity.AlertRule;

import java.time.OffsetDateTime;

public class AlertRuleConvert {
    // DTO转换为实体
    public static AlertRule ToEntity(AlertRuleCreateCommandDTO commandDTO) {
        return AlertRule.builder()
                .ruleName(commandDTO.getRuleName())
                .dataType(commandDTO.getDataType())
                .operator(commandDTO.getOperator())
                .threshold(commandDTO.getThreshold())
                .alertLevel(commandDTO.getAlertLevel())
                .description(commandDTO.getDescription())
                .isActive(commandDTO.getIsActive())
                .createdAt(OffsetDateTime.now())
                .build();
    }

    // 实体转换为ResponseDTO
    public static AlertRuleResponseDTO ToResponseDTO(AlertRule alertRule) {
        return AlertRuleResponseDTO.builder()
                .id(alertRule.getId())
                .ruleName(alertRule.getRuleName())
                .dataType(alertRule.getDataType())
                .operator(alertRule.getOperator())
                .threshold(alertRule.getThreshold())
                .alertLevel(alertRule.getAlertLevel())
                .description(alertRule.getDescription())
                .isActive(alertRule.getIsActive())
                .createdAt(alertRule.getCreatedAt())
                .build();
    }
}
