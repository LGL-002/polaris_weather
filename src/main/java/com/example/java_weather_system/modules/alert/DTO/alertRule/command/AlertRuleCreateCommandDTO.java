package com.example.java_weather_system.modules.alert.DTO.alertRule.command;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AlertRuleCreateCommandDTO {
    @NotBlank(message = "规则名称不能为空")
    private String ruleName;

    @NotBlank(message = "数据类型不能为空")
    @Pattern(regexp = "^(precipitation|temperature|wind_speed)$",
            message = "数据类型仅支持 precipitation, temperature, wind_speed")
    private String dataType;

    @NotBlank(message = "操作符不能为空")
    @Pattern(regexp = "^(>|<|>=|<=|=)$",
            message = "操作符仅支持 >, <, >=, <=, =")
    private String operator;

    @NotNull(message = "阈值不能为空")
    @DecimalMin(value = "0.0", inclusive = false, message = "阈值必须大于0")
    private BigDecimal threshold;

    @NotBlank(message = "预警等级不能为空")
    @Pattern(regexp = "^(红色|橙色|黄色)$",
            message = "预警等级仅支持 红色, 橙色, 黄色")
    private String alertLevel;

    private String description;

    private Boolean isActive = true;   // 默认启用
}
