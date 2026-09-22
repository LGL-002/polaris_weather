package com.example.java_weather_system.modules.alert.DTO.alertRule.command;

import lombok.Data;

@Data
public class AlertRuleQueryCommandDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String keyword;          // 规则名称模糊搜索
    private String dataType;         // 精确筛选
    private String alertLevel;       // 精确筛选
    private Boolean isActive;        // 是否启用
}