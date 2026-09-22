package com.example.java_weather_system.modules.alert.DTO.alertRule.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Builder
@Data
public class AlertRuleResponseDTO {
    private Long id;
    private String ruleName;
    private String dataType;
    private String operator;
    private BigDecimal threshold;
    private String alertLevel;
    private String description;
    private Boolean isActive;
    private OffsetDateTime createdAt;
}
