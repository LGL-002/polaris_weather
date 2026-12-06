package com.example.java_weather_system.modules.notification.convert;

import com.example.java_weather_system.modules.notification.DTO.response.AlertNotificationResponseDTO;
import com.example.java_weather_system.modules.notification.entity.AlertNotification;

/**
 * 通知实体与响应 DTO 转换。
 */
public class AlertNotificationConvert {

    public static AlertNotificationResponseDTO toResponseDTO(AlertNotification entity) {
        return AlertNotificationResponseDTO.builder()
                .id(entity.getId())
                .alertRecordId(entity.getAlertRecordId())
                .title(entity.getTitle())
                .content(entity.getContent())
                .alertLevel(entity.getAlertLevel())
                .isRead(entity.getIsRead())
                .readAt(entity.getReadAt())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
