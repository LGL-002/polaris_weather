package com.example.java_weather_system.modules.notification.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 预警通知响应 DTO。
 *
 * <p>带 alertRecordId：前端点击通知可跳转预警详情/处理页，不需要再查一次映射关系。
 */
@Data
@Builder
public class AlertNotificationResponseDTO {

    private Long id;

    private Long alertRecordId;

    private String title;

    private String content;

    /** 红色 / 橙色 / 黄色 */
    private String alertLevel;

    private Boolean isRead;

    private OffsetDateTime readAt;

    private OffsetDateTime createdAt;
}
