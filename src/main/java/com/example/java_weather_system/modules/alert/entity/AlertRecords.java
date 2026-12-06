package com.example.java_weather_system.modules.alert.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.example.java_weather_system.modules.alert.enumClass.AlertStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@TableName("alert_records")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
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

    /**
     * 历史布尔字段，仅为兼容旧数据与旧前端契约保留。
     *
     * <p>新代码一律以 {@link #status} 为准（见 {@link AlertStatus}），
     * 不再读写本字段做业务判断；ResponseDTO 的 isResolved 由 status 推导。
     */
    @TableField("is_resolved")
    private Boolean isResolved;

    /**
     * 四态处理状态，取值见 {@link AlertStatus} 的 code。
     *
     * <p>实体里用 String 而非枚举：与项目 alertLevel 等字符串字段风格一致，
     * 避免引入 EnumTypeHandler 的隐式转换；业务判断统一引用枚举常量。
     */
    @TableField("status")
    private String status;

    /** 处理人 users.id；系统静默关闭（AUTO_RESOLVED / EXPIRED）时为空 */
    @TableField("resolved_by")
    private Long resolvedBy;

    /** 处理时间；PENDING 状态为空 */
    @TableField("resolved_at")
    private OffsetDateTime resolvedAt;

    /** 人工处理备注或系统自动关闭原因 */
    @TableField("resolve_remark")
    private String resolveRemark;
}
