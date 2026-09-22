package com.example.java_weather_system.modules.region.convert;

import com.example.java_weather_system.infrastructure.qweather.DTO.CityInfoDTO;
import com.example.java_weather_system.modules.region.DTO.response.RegionCommonResponseDTO;
import com.example.java_weather_system.modules.region.entity.Region;

import java.time.OffsetDateTime;

public class RegionConvert {
    /**
     * 和风天气城市信息 → Region实体
     */
    public static Region cityToEntity(CityInfoDTO cityInfoDTO, Long createId){
        return Region.builder()
                .name(cityInfoDTO.getName())
                .code(cityInfoDTO.getId())
                .regionType("administrative")
                .latitude(cityInfoDTO.getLat())
                .longitude(cityInfoDTO.getLon())
                .elevation(null)
                .landType(cityInfoDTO.getLandType())
                .creatorId(createId)
                .createdAt(OffsetDateTime.now())
                .build();
    }
    /**
     * Region实体 → RegionCommonResponseDTO(城市信息通用返回)
     */
    public static RegionCommonResponseDTO EntityToResponse(Region region){
        return RegionCommonResponseDTO.builder()
                .regionId(region.getId())
                .name(region.getName())
                .code(region.getCode())
                .regionType(region.getRegionType())
                .lat(region.getLatitude())
                .lon(region.getLongitude())
                .elevation(region.getElevation())
                .landType(region.getLandType())
                .creatorId(region.getCreatorId())
                .createAt(region.getCreatedAt())
                .build();
    }
}
