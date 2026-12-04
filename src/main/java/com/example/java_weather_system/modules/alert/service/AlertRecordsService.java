package com.example.java_weather_system.modules.alert.service;

import com.example.java_weather_system.modules.alert.DTO.alertRecords.command.AlertRecordsQueryCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRecords.response.AlertRecordsResponseDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.alert.entity.AlertRecords;

public interface AlertRecordsService {
    // 保存报警记录
    void save(AlertRecords record);
    // 分页查询报警记录
    PageResponseDTO<AlertRecordsResponseDTO> queryPage(AlertRecordsQueryCommandDTO commandDTO);

    /**
     * 判断「同区域 + 同规则」是否已存在未解决的预警记录。
     *
     * <p>用途：定时检测任务去重。气象数据每小时刷新一次，若持续超阈值，
     * 没有这个判断就会每小时生成一条重复记录，把预警列表刷屏。
     * 运营处理（is_resolved = true）之后允许再次生成。
     */
    boolean existsUnresolved(Long regionId, Long alertRuleId);
//    // 手动触发预警监测
//    AlertRecordsResponseDTO trigger();
}
