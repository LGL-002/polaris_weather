package com.example.java_weather_system.modules.notification.DTO.command;

import lombok.Data;

/**
 * 我的通知分页查询入参。
 *
 * <p>不接收 userId：接收人强制取当前登录用户，防止前端传他人 ID 越权查看。
 */
@Data
public class NotificationQueryCommandDTO {

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    /** 已读过滤：null=全部，true=仅已读，false=仅未读 */
    private Boolean isRead;
}
