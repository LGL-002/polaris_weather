package com.example.java_weather_system.modules.notification.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.java_weather_system.modules.notification.entity.AlertNotification;
import org.apache.ibatis.annotations.Mapper;

/**
 * 预警通知 Mapper。
 *
 * <p>查询条件简单（按用户 + 已读状态过滤），LambdaQueryWrapper 即可覆盖，
 * 无需手写 XML SQL。
 */
@Mapper
public interface AlertNotificationMapper extends BaseMapper<AlertNotification> {
}
