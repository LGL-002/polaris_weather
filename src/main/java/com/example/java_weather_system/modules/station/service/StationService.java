package com.example.java_weather_system.modules.station.service;

import com.example.java_weather_system.modules.station.DTO.command.StationCreateCommandDTO;
import com.example.java_weather_system.modules.station.DTO.command.StationQueryCommandDTO;
import com.example.java_weather_system.modules.station.DTO.command.StationUpdateCommandDTO;
import com.example.java_weather_system.modules.station.DTO.response.StationResponseDTO;
import com.example.java_weather_system.modules.station.entity.Station;

import java.util.List;

public interface StationService {
    // 创建数据采集点
    StationResponseDTO create(StationCreateCommandDTO commandDTO);
    // 更新数据采集点
    StationResponseDTO update(Long id,StationUpdateCommandDTO commandDTO);
    // 根据id获取采集点信息(单个)
    StationResponseDTO getById(Long id);
    // 分页查询采集点列表
    List<StationResponseDTO> list(StationQueryCommandDTO cmd);
    // 软删除采集点
    void delete(Long id);
    /** 导出所有启用采集点为 GeoJSON */
    String exportGeoJson();
}
