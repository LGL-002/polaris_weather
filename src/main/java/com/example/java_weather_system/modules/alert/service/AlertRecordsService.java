package com.example.java_weather_system.modules.alert.service;

import com.example.java_weather_system.modules.alert.DTO.alertRecords.command.AlertRecordsQueryCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRecords.response.AlertRecordsResponseDTO;
import com.example.java_weather_system.modules.alert.entity.AlertRecords;
import com.example.java_weather_system.common.response.PageResponseDTO;

public interface AlertRecordsService {
    // 保存报警记录
    void save(AlertRecords record);

    // 分页查询报警记录
    PageResponseDTO<AlertRecordsResponseDTO> queryPage(AlertRecordsQueryCommandDTO commandDTO);

    /**
     * 判断「同区域 + 同规则」是否已存在 PENDING（待处理）的预警记录。
     *
     * <p>用途：定时检测任务去重。气象数据每小时刷新一次，若持续超阈值，
     * 没有这个判断就会每小时生成一条重复记录，把预警列表刷屏。
     * 记录进入任何终态（人工处理 / 恢复静默 / 超时静默）后允许再次生成，
     * 即一次气象事件结束后再次超阈值，会作为一次新事件重新告警。
     */
    boolean existsPending(Long regionId, Long alertRuleId);

    /**
     * 管理员人工处理预警：PENDING → MANUAL_RESOLVED。
     *
     * @param id           预警记录 ID
     * @param remark       处理备注，为空时使用默认文案
     * @param operatorUserId 当前操作管理员 ID，落 resolved_by 留痕
     */
    void resolveManually(Long id, String remark, Long operatorUserId);

    /**
     * 恢复静默：扫描全部 PENDING 记录，最新实测值已不满足触发条件的，
     * 置为 AUTO_RESOLVED。
     *
     * <p>最新数据缺失或字段为空的记录跳过（不判恢复），交给超时兜底，
     * 避免区域断数据期间误关正在发生的预警。
     *
     * @return 本次自动关闭的记录数
     */
    int autoResolveRecoveredAlerts();

    /**
     * 超时静默：created_at 超过指定小时数仍为 PENDING 的记录，置为 EXPIRED。
     *
     * @param expireHours 超时小时数，来自 app.alert.expire-hours 配置
     * @return 本次超时关闭的记录数
     */
    int expirePendingAlerts(int expireHours);
}
