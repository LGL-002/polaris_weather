package com.example.java_weather_system.modules.station.service.impl;

import cn.hutool.core.util.StrUtil;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.mapper.RegionMapper;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.modules.station.DTO.command.StationCreateCommandDTO;
import com.example.java_weather_system.modules.station.DTO.command.StationQueryCommandDTO;
import com.example.java_weather_system.modules.station.DTO.command.StationUpdateCommandDTO;
import com.example.java_weather_system.modules.station.DTO.response.StationResponseDTO;
import com.example.java_weather_system.modules.station.convert.StationConvert;
import com.example.java_weather_system.modules.station.entity.Station;
import com.example.java_weather_system.modules.station.mapper.StationMapper;
import com.example.java_weather_system.modules.station.service.StationService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class StationServiceImpl implements StationService {

    @Resource
    private StationMapper stationMapper;

    @Resource
    private RegionService regionService;

    // 创建数据采集点
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StationResponseDTO create(StationCreateCommandDTO cmd) {
        // 1.校验地区
        Region region= regionService.getRegionById(cmd.getRegionId());
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }

        // 2.校验StationCode唯一
        if (StrUtil.isNotBlank(cmd.getStationCode()) &&
                stationMapper.countByStationCode(cmd.getStationCode(),null)>0){
            throw new BusinessException(ResultCode.PARAM_ERROR,"采集点编码已存在: " + cmd.getStationCode());
        }

        // 3.组装
        Station s = Station.builder()
                .name(cmd.getName())
                .stationCode(cmd.getStationCode())
                .regionId(cmd.getRegionId())
                .qweatherLocationId(cmd.getQweatherLocationId())
                .provider(cmd.getProvider())
                .isActive(cmd.getIsActive() == null || cmd.getIsActive())
                .longitude(cmd.getLongitude())
                .latitude(cmd.getLatitude())
                .createdAt(OffsetDateTime.now())
                .build();

        // 4.插入(含POSTGis点)
        stationMapper.insertWithLocation(s);
        log.info("采集点创建成功: id={}, name={}, lon={}, lat={}",
                s.getId(), s.getName(),
                s.getLongitude(), s.getLatitude());

        // 5. 回填 regionName
        StationResponseDTO dto = StationConvert.toResponseDTO(s);
        dto.setRegionName(region.getName());
        return dto;
    }

    // 更新数据采集点
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StationResponseDTO update(Long id, StationUpdateCommandDTO cmd) {
        // 1. 校验存在
        Station existing = stationMapper.selectByIdWithLocation(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "采集点不存在: " + id);
        }

        // 2. 校验区域
        Region region = regionService.getRegionById(cmd.getRegionId());
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND,HttpStatus.NOT_FOUND);
        }

        // 3. 校验 stationCode 唯一（排除自身）
        if (StrUtil.isNotBlank(cmd.getStationCode())
                && stationMapper.countByStationCode(cmd.getStationCode(), id) > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR,
                    "采集点编码已存在: " + cmd.getStationCode());
        }

        // 4. 更新
        existing.setName(cmd.getName());
        existing.setStationCode(cmd.getStationCode());
        existing.setRegionId(cmd.getRegionId());
        existing.setProvider(cmd.getProvider());
        existing.setQweatherLocationId(cmd.getQweatherLocationId());
        existing.setIsActive(cmd.getIsActive());

        stationMapper.updateStation(existing);

        log.info("采集点更新成功: id={}", id);

        StationResponseDTO dto = StationConvert.toResponseDTO(existing);
        dto.setRegionName(region.getName());
        return dto;
    }

    // 根据id获取采集点信息(单个)
    @Override
    public StationResponseDTO getById(Long id) {
        Station station = stationMapper.selectByIdWithLocation(id);
        if (station == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "采集点不存在: " + id);
        }
        StationResponseDTO dto = StationConvert.toResponseDTO(station);
        Region region = regionService.getRegionById(station.getRegionId());
        dto.setRegionName(region != null ? region.getName() : null);
        return dto;
    }

    // 分页查询采集点列表
    @Override
    public List<StationResponseDTO> list(StationQueryCommandDTO cmd) {
        List<Station> list = stationMapper.listWithLocation(
                cmd.getRegionId(), cmd.getIsActive(), cmd.getKeyword());

        if (list.isEmpty()) return List.of();

        // 批量补区域名
        Set<Long> regionIds = list.stream()
                .map(Station::getRegionId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, String> regionNameMap = regionIds.isEmpty()
                ? Map.of()
                : regionService.listByIds(regionIds).stream()
                .collect(Collectors.toMap(Region::getId, Region::getName));

        return list.stream()
                .map(s -> {
                    StationResponseDTO dto = StationConvert.toResponseDTO(s);
                    dto.setRegionName(regionNameMap.get(s.getRegionId()));
                    return dto;
                })
                .toList();
    }

    // 软删除采集点
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        int rows = stationMapper.softDeleteById(id);
        if (rows == 0) {
            log.info("删除不存在的采集点，忽略: id={}", id);
            return;
        }
        log.info("采集点已软删除: id={}", id);
    }

    // 导出所有启用采集点为 GeoJSON
    @Override
    public String exportGeoJson() {
        return stationMapper.exportAsGeoJson();
    }
}
