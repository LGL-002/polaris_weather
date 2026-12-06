package com.example.java_weather_system.modules.alert.DTO.alertRecords.command;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员人工处理预警的入参。
 *
 * <p>备注可选：为空时服务端给默认文案，长度上限与 DB 列 VARCHAR(500) 对齐，
 * 超长在 Controller 入参校验阶段直接拦截，不落到 SQL 层报错。
 */
@Data
public class AlertResolveCommandDTO {

    /** 处理备注，如「已电话通知属地防汛办，启动避洪转移」 */
    @Size(max = 500, message = "处理备注不能超过500字")
    private String remark;
}
