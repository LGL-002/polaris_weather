package com.example.java_weather_system.modules.alert.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("alert_rules")
@Data
@Builder
public class AlertRule {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("rule_name")
    private String ruleName;

    @TableField("data_type")
    private String dataType;

    private String operator;

    private BigDecimal threshold;

    @TableField("alert_level")
    private String alertLevel;

    private String description;

    @TableField("is_active")
    private Boolean isActive;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
