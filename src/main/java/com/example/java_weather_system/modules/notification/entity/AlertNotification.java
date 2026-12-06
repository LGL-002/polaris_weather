package com.example.java_weather_system.modules.notification.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 预警通知实体，对应 alert_notifications 表。
 *
 * <p>一条预警产生时，向全体 active 管理员各写一行，各自维护已读状态。
 * 通知与预警生命周期绑定：预警记录删除时由外键级联删除通知。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("alert_notifications")
public class AlertNotification {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联预警记录 alert_records.id */
    @TableField("alert_record_id")
    private Long alertRecordId;

    /** 接收管理员 users.id */
    @TableField("user_id")
    private Long userId;

    /** 通知标题，服务端按模板组装 */
    private String title;

    /** 通知正文，含区域、实测值、阈值与防范提示 */
    private String content;

    /** 预警级别（红色/橙色/黄色），冗余存以便前端直接标色 */
    @TableField("alert_level")
    private String alertLevel;

    /** 已读标记 */
    @TableField("is_read")
    private Boolean isRead;

    /** 已读时间 */
    @TableField("read_at")
    private OffsetDateTime readAt;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
