package com.example.java_weather_system.modules.notification.service;

import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.alert.entity.AlertRecords;
import com.example.java_weather_system.modules.alert.entity.AlertRule;
import com.example.java_weather_system.modules.notification.DTO.command.NotificationQueryCommandDTO;
import com.example.java_weather_system.modules.notification.DTO.response.AlertNotificationResponseDTO;
import com.example.java_weather_system.modules.region.entity.Region;

/**
 * 预警通知服务。
 *
 * <p>职责边界：只管通知的生成、查询与已读状态，不参与预警状态机判定。
 * 一期通过前端轮询未读数实现「广播」体感，后续升级 SSE 时本接口不变。
 */
public interface AlertNotificationService {

    /**
     * 预警产生后向全体 active 管理员广播通知（每人一行）。
     *
     * <p>best-effort 语义：单个管理员写入失败只记日志不中断其余投递；
     * 调用方（定时任务）也会整体兜底 try/catch，通知失败不影响预警主链路。
     *
     * @param record 新产生的预警记录（需已入库，含 id）
     * @param region 预警区域
     * @param rule   命中的预警规则
     */
    void broadcast(AlertRecords record, Region region, AlertRule rule);

    /**
     * 分页查询当前登录用户自己的通知。
     */
    PageResponseDTO<AlertNotificationResponseDTO> queryMyNotifications(
            NotificationQueryCommandDTO query, Long userId);

    /**
     * 当前用户的未读通知数，供前端定时轮询展示红点。
     */
    long countUnread(Long userId);

    /**
     * 单条标记已读。已读是幂等操作，重复调用不报错；
     * 通知不属于当前用户时按不存在处理，避免泄露他人数据是否存在。
     */
    void markRead(Long id, Long userId);

    /**
     * 当前用户全部未读通知一次性标记已读。
     *
     * @return 本次标记的条数
     */
    int markAllRead(Long userId);
}
