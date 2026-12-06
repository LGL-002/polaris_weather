package com.example.java_weather_system.modules.alert.DTO.alertRecords.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;


@Data
@Builder
public class AlertRecordsResponseDTO {
    private Long id;
    private Long regionId;
    private String regionName;
    private Long alertRuleId;
    private String ruleName;
    private String alertLevel; // 红色/橙色/黄色
    private String dataType;
    private BigDecimal triggeredValue;
    private OffsetDateTime createdAt;

    /**
     * 兼容旧前端的布尔语义：非 PENDING 即 true。
     * 新前端请优先使用 status / statusLabel 区分人工处理与系统静默。
     */
    private Boolean isResolved;

    /** 四态状态码：PENDING / MANUAL_RESOLVED / AUTO_RESOLVED / EXPIRED */
    private String status;

    /** 状态中文名，前端可直接展示，无需自己维护映射 */
    private String statusLabel;

    /** 处理人用户 ID；系统静默关闭时为 null */
    private Long resolvedBy;

    /** 处理时间；待处理时为 null */
    private OffsetDateTime resolvedAt;

    /** 人工备注或系统自动关闭原因 */
    private String resolveRemark;
}
