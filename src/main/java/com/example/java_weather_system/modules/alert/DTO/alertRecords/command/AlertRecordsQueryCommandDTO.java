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
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startTime;  // 开始时间（可选）

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;    // 结束时间（可选）
}
