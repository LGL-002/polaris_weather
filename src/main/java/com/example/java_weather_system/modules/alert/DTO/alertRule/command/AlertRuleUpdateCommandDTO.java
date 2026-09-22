package com.example.java_weather_system.modules.alert.DTO.alertRule.command;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AlertRuleUpdateCommandDTO {

    private String ruleName;

    @Pattern(regexp = "^(precipitation|temperature|wind_speed)$",
            message = "数据类型仅支持 precipitation, temperature, wind_speed")
    private String dataType;

    @Pattern(regexp = "^(>|<|>=|<=|=)$",
            message = "操作符仅支持 >, <, >=, <=, =")
    private String operator;

    @DecimalMin(value = "0.0", inclusive = false, message = "阈值必须大于0")
    private BigDecimal threshold;

    @Pattern(regexp = "^(红色|橙色|黄色)$",
            message = "预警等级仅支持 红色, 橙色, 黄色")
    private String alertLevel;

    private String description;

    private Boolean isActive;
}
