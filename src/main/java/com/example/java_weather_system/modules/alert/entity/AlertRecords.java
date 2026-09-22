package com.example.java_weather_system.modules.alert.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("alert_records")
@Data
@Builder
public class AlertRecords {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("region_id")
    private Long regionId;

    @TableField("weather_data_id")
    private Long weatherDataId;

    @TableField("alert_rule_id")
    private Long alertRuleId;

    @TableField("triggered_value")
    private BigDecimal triggeredValue;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;

    @TableField("is_resolved")
    private Boolean isResolved;
}
