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
//    // 手动触发预警监测
//    AlertRecordsResponseDTO trigger();
}
