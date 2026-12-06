package com.example.java_weather_system.modules.notification.controller;

import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.notification.DTO.command.NotificationQueryCommandDTO;
import com.example.java_weather_system.modules.notification.DTO.response.AlertNotificationResponseDTO;
import com.example.java_weather_system.modules.notification.service.AlertNotificationService;
import com.example.java_weather_system.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 预警通知接口。
 *
 * <p>全部为「我的通知」语义，userId 强制取当前登录用户，不接受前端传参；
 * 登录即可访问（anyRequest().authenticated()），无需管理员角色。
 * 实际对外路径由 WebConfig 统一追加 /api/v1 前缀。
 */
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class AlertNotificationController {

    private final AlertNotificationService alertNotificationService;

    /** 我的通知分页，支持按已读/未读过滤 */
    @GetMapping("/page")
    public Result<PageResponseDTO<AlertNotificationResponseDTO>> page(
            @Valid NotificationQueryCommandDTO query) {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(alertNotificationService.queryMyNotifications(query, userId));
    }

    /**
     * 未读数。前端轮询入口，建议间隔 30~60 秒；
     * 返回纯数字长整型，前端直接展示红点角标。
     */
    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(alertNotificationService.countUnread(userId));
    }

    /** 单条标记已读（幂等） */
    @PostMapping("/{id:\\d+}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        alertNotificationService.markRead(id, userId);
        return Result.success();
    }

    /** 全部标记已读，返回本次标记条数 */
    @PostMapping("/read-all")
    public Result<Integer> markAllRead() {
        Long userId = SecurityUtils.getCurrentUserId();
        return Result.success(alertNotificationService.markAllRead(userId));
    }
}
