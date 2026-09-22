package com.example.java_weather_system.modules.alert.convert;

import com.example.java_weather_system.modules.alert.DTO.alertRecords.response.AlertRecordsResponseDTO;
import com.example.java_weather_system.modules.alert.entity.AlertRecords;
import com.example.java_weather_system.modules.alert.entity.AlertRule;
import com.example.java_weather_system.modules.region.entity.Region;

public class AlertRecordsConvert {

    //转换成responseDTO
    public static AlertRecordsResponseDTO ToResponseDTO(AlertRecords records, Region region, AlertRule alertRule) {
        return AlertRecordsResponseDTO.builder()
                .id(records.getId())
                .regionId(records.getRegionId())
                .regionName(region.getName())
                .alertRuleId(records.getAlertRuleId())
                .ruleName(alertRule.getRuleName())
                .alertLevel(alertRule.getAlertLevel())
                .dataType(alertRule.getDataType())
                .triggeredValue(records.getTriggeredValue())
                .createdAt(records.getCreatedAt())
                .isResolved(records.getIsResolved())
                .build();
    }
}
