package com.example.java_weather_system.modules.alert.DTO.alertRecords.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;


@Data
@Builder
public class AlertRecordsResponseDTO {
    private Long id;
    private Long regionId;
    private String regionName;
    private Long alertRuleId;
    private String ruleName;
    private String alertLevel; // 红色/橙色/黄色
    private String dataType;
    private BigDecimal triggeredValue;
    private OffsetDateTime createdAt;
    private Boolean isResolved;
}
