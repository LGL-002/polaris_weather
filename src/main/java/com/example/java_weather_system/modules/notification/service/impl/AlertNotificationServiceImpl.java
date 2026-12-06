package com.example.java_weather_system.modules.notification.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.alert.entity.AlertRecords;
import com.example.java_weather_system.modules.alert.entity.AlertRule;
import com.example.java_weather_system.modules.alert.service.AlertEvaluator;
import com.example.java_weather_system.modules.notification.DTO.command.NotificationQueryCommandDTO;
import com.example.java_weather_system.modules.notification.DTO.response.AlertNotificationResponseDTO;
import com.example.java_weather_system.modules.notification.convert.AlertNotificationConvert;
import com.example.java_weather_system.modules.notification.entity.AlertNotification;
import com.example.java_weather_system.modules.notification.mapper.AlertNotificationMapper;
import com.example.java_weather_system.modules.notification.service.AlertNotificationService;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.user.entity.User;
import com.example.java_weather_system.modules.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertNotificationServiceImpl implements AlertNotificationService {

    private final AlertNotificationMapper notificationMapper;
    private final UserMapper userMapper;
    private final AlertEvaluator alertEvaluator;

    /**
     * 广播实现说明：
     * 1. 接收人限定 admin + ACTIVE + 未软删，停用/删除账号不投递；
     * 2. 文案在服务端一次组装，所有接收人共享，避免循环里重复拼接；
     * 3. 逐人插入并单独 try/catch：通知是 best-effort 旁路，
     *    一个人失败不能影响其他管理员接收，更不能反噬预警入库主流程。
     */
    @Override
    public void broadcast(AlertRecords record, Region region, AlertRule rule) {
        if (record == null || record.getId() == null || region == null || rule == null) {
            log.warn("预警广播参数不完整，跳过通知写入: recordId={}",
                    record == null ? null : record.getId());
            return;
        }

        List<User> admins = userMapper.selectList(new LambdaQueryWrapper<User>()
                .eq(User::getRole, "admin")
                .eq(User::getStatus, "ACTIVE")
                .eq(User::isDeleted, false));
        if (admins.isEmpty()) {
            log.warn("没有处于 ACTIVE 状态的管理员，预警【{}】无法广播", record.getId());
            return;
        }

        String title = buildTitle(region, rule);
        String content = buildContent(record, region, rule);

        int delivered = 0;
        for (User admin : admins) {
            try {
                AlertNotification notification = AlertNotification.builder()
                        .alertRecordId(record.getId())
                        .userId(admin.getId())
                        .title(title)
                        .content(content)
                        .alertLevel(rule.getAlertLevel())
                        .isRead(false)
                        .build();
                notificationMapper.insert(notification);
                delivered++;
            } catch (Exception e) {
                // 旁路失败只记日志：吞掉单人投递异常，保证其余管理员的通知不受影响
                log.error("预警通知写入失败: recordId={}, userId={}", record.getId(), admin.getId(), e);
            }
        }
        log.info("预警【{}】广播完成，应投递 {} 人，成功 {} 人", record.getId(), admins.size(), delivered);
    }

    @Override
    public PageResponseDTO<AlertNotificationResponseDTO> queryMyNotifications(
            NotificationQueryCommandDTO query, Long userId) {
        Page<AlertNotification> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<AlertNotification> wrapper = new LambdaQueryWrapper<AlertNotification>()
                .eq(AlertNotification::getUserId, userId)
                .orderByDesc(AlertNotification::getCreatedAt);
        if (query.getIsRead() != null) {
            wrapper.eq(AlertNotification::getIsRead, query.getIsRead());
        }
        Page<AlertNotification> result = notificationMapper.selectPage(page, wrapper);

        List<AlertNotificationResponseDTO> list = result.getRecords().stream()
                .map(AlertNotificationConvert::toResponseDTO)
                .toList();
        return new PageResponseDTO<>(list, result.getTotal(), query.getPageNum(), query.getPageSize());
    }

    @Override
    public long countUnread(Long userId) {
        Long count = notificationMapper.selectCount(new LambdaQueryWrapper<AlertNotification>()
                .eq(AlertNotification::getUserId, userId)
                .eq(AlertNotification::getIsRead, false));
        return count == null ? 0 : count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long id, Long userId) {
        AlertNotification notification = notificationMapper.selectById(id);
        // 不存在或不属于当前用户统一报同一个错误，避免通过接口探测他人通知是否存在
        if (notification == null || !userId.equals(notification.getUserId())) {
            throw BusinessException.withMessageAndStatus(
                    ResultCode.NOTIFICATION_NOT_EXIST,
                    "通知不存在或不属于当前用户: " + id,
                    HttpStatus.NOT_FOUND);
        }
        // 幂等：已读通知再次调用直接返回，前端重复点击不会报错
        if (Boolean.TRUE.equals(notification.getIsRead())) {
            return;
        }
        AlertNotification update = new AlertNotification();
        update.setId(id);
        update.setIsRead(true);
        update.setReadAt(OffsetDateTime.now());
        notificationMapper.updateById(update);
    }

    @Override
    public int markAllRead(Long userId) {
        // 一条 UPDATE 完成，条件携带 is_read=false 使重复调用影响行数为 0，天然幂等
        LambdaUpdateWrapper<AlertNotification> wrapper = new LambdaUpdateWrapper<AlertNotification>()
                .eq(AlertNotification::getUserId, userId)
                .eq(AlertNotification::getIsRead, false)
                .set(AlertNotification::getIsRead, true)
                .set(AlertNotification::getReadAt, OffsetDateTime.now());
        return notificationMapper.update(null, wrapper);
    }

    /**
     * 标题模板：【红色预警】北京市特大暴雨
     */
    private String buildTitle(Region region, AlertRule rule) {
        return "【" + rule.getAlertLevel() + "预警】" + region.getName() + rule.getRuleName();
    }

    /**
     * 正文模板：区域 + 监测项实测值 + 触发条件 + 规则自带的防范提示。
     * 例：北京市当前降水量 85.00mm，触发规则「特大暴雨」（>50.00mm）。降水量超过 50mm，请……
     */
    private String buildContent(AlertRecords record, Region region, AlertRule rule) {
        String dataTypeName = alertEvaluator.displayNameOf(rule.getDataType());
        String unit = alertEvaluator.unitOf(rule.getDataType());
        return region.getName()
                + "当前" + dataTypeName + " " + record.getTriggeredValue() + unit
                + "，触发规则「" + rule.getRuleName() + "」"
                + "（" + rule.getOperator() + rule.getThreshold() + unit + "）。"
                + rule.getDescription();
    }
}
