package com.example.java_weather_system.modules.station.convert;

import com.example.java_weather_system.modules.station.DTO.response.StationResponseDTO;
import com.example.java_weather_system.modules.station.entity.Station;

public class StationConvert {
    public static StationResponseDTO toResponseDTO(Station station) {
        if (station == null) return null;
        return StationResponseDTO.builder()
                .id(station.getId())
                .name(station.getName())
                .stationCode(station.getStationCode())
                .regionId(station.getRegionId())
                .longitude(station.getLongitude())
                .latitude(station.getLatitude())
                .provider(station.getProvider())
                .qweatherLocationId(station.getQweatherLocationId())
                .isActive(station.getIsActive())
                .createdAt(station.getCreatedAt())
                .build();
    }
}
