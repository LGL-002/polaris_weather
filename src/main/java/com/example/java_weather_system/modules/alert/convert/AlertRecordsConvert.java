package com.example.java_weather_system.modules.alert.convert;

import com.example.java_weather_system.modules.alert.DTO.alertRecords.response.AlertRecordsResponseDTO;
import com.example.java_weather_system.modules.alert.entity.AlertRecords;
import com.example.java_weather_system.modules.alert.entity.AlertRule;
import com.example.java_weather_system.modules.alert.enumClass.AlertStatus;
import com.example.java_weather_system.modules.region.entity.Region;

public class AlertRecordsConvert {

    /**
     * 实体转响应 DTO。
     *
     * <p>isResolved 不再读实体的历史布尔列，而是由四态 status 推导，
     * 保证「静默关闭」在旧前端也呈现为已处理，契约不破裂。
     */
    public static AlertRecordsResponseDTO ToResponseDTO(AlertRecords records, Region region, AlertRule alertRule) {
        return AlertRecordsResponseDTO.builder()
                .id(records.getId())
                .regionId(records.getRegionId())
                .regionName(region == null ? null : region.getName())
                .alertRuleId(records.getAlertRuleId())
                .ruleName(alertRule == null ? null : alertRule.getRuleName())
                .alertLevel(alertRule == null ? null : alertRule.getAlertLevel())
                .dataType(alertRule == null ? null : alertRule.getDataType())
                .triggeredValue(records.getTriggeredValue())
                .createdAt(records.getCreatedAt())
                // 布尔契约由状态机推导，不直接信任历史 is_resolved 列
                .isResolved(AlertStatus.isResolved(records.getStatus()))
                .status(records.getStatus())
                .statusLabel(AlertStatus.labelOf(records.getStatus()))
                .resolvedBy(records.getResolvedBy())
                .resolvedAt(records.getResolvedAt())
                .resolveRemark(records.getResolveRemark())
                .build();
    }
}
