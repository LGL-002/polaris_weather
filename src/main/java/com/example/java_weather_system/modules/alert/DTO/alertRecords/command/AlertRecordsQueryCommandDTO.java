package com.example.java_weather_system.modules.alert.DTO.alertRecords.command;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
public class AlertRecordsQueryCommandDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private Long regionId;
    private Long alertRuleId;
    private Boolean isResolved;

    /**
     * 四态状态过滤（PENDING / MANUAL_RESOLVED / AUTO_RESOLVED / EXPIRED）。
     *
     * <p>与 isResolved 并存：isResolved 兼容旧前端的布尔筛选，
     * status 提供精确到静默/人工的筛选；Service 层做白名单校验。
     */
    private String status;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startTime;  // 开始时间（可选）

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;    // 结束时间（可选）
}
