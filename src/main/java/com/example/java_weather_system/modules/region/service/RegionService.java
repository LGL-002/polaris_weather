package com.example.java_weather_system.modules.region.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.example.java_weather_system.infrastructure.qweather.DTO.CityInfoDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionCreateCommandDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionQueryCommandDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionSearchCommandDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionUpdateCommandDTO;
import com.example.java_weather_system.modules.region.DTO.response.RegionCommonResponseDTO;
import com.example.java_weather_system.modules.region.entity.Region;

import java.util.List;

public interface RegionService extends IService<Region> {
    //城市搜索
    List<CityInfoDTO> searchRegion(RegionSearchCommandDTO commandDTO);
    //创建地区
    RegionCommonResponseDTO createRegion(RegionCreateCommandDTO commandDTO,Long Id);
    //获取地区详情
    RegionCommonResponseDTO getRegion(RegionCreateCommandDTO commandDTO);
    //获取地区列表
    PageResponseDTO<RegionCommonResponseDTO> getRegionList(RegionQueryCommandDTO commandDTO);
    //更新地区
    void updateRegion(RegionUpdateCommandDTO commandDTO);
    //软删除地区
    void deleteRegion(Long id);

    //通用方法
    //获取所有地区列表
    List<Region> list();

    //根据id获取地区详情
    Region getRegionById(Long id);
}
