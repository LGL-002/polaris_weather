package com.example.java_weather_system.modules.region.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionQueryCommandDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionSearchCommandDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionUpdateCommandDTO;
import com.example.java_weather_system.infrastructure.qweather.QWeatherClient;
import com.example.java_weather_system.infrastructure.qweather.DTO.CityInfoDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionCreateCommandDTO;
import com.example.java_weather_system.modules.region.DTO.response.RegionCommonResponseDTO;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.enumClass.RegionLandType;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.modules.region.mapper.RegionMapper;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.modules.region.convert.RegionConvert;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RegionServiceImpl extends ServiceImpl<RegionMapper, Region> implements RegionService {

    @Resource
    private RegionMapper regionMapper;
    @Resource
    private QWeatherClient qWeatherClient;

    //根据地区名搜索地区业务处理
    @Override
    public List<CityInfoDTO> searchRegion(RegionSearchCommandDTO commandDTO) {
        //调用和风天气API接口
        List<CityInfoDTO> cities = qWeatherClient.searchCity(commandDTO.getName());
        return cities.stream()
                .sorted(Comparator
                        .comparingInt((CityInfoDTO c) -> {
                            // 市级优先
                            if ("city".equals(c.getLandType()) || "市级".equals(c.getLandType())) return 0;
                            if ("district".equals(c.getLandType())) return 1;
                            return 2;
                        })
                        .thenComparingInt(c -> {
                            // 名称完全匹配优先
                            if (c.getName().equals(commandDTO.getName())) return 0;
                            if (c.getName().contains(commandDTO.getName())) return 1;
                            return 2;
                        })
                )
                .collect(Collectors.toList());
    }

    //创建地区业务处理
    @Override
    public RegionCommonResponseDTO createRegion(RegionCreateCommandDTO commandDTO,Long createId) {
        //调用和风天气API接口
        List<CityInfoDTO> cities = searchRegion(new RegionSearchCommandDTO(commandDTO));
        if (cities == null || cities.isEmpty()) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
        CityInfoDTO city = cities.get(0);
        //判断地区是否已存在
        LambdaQueryWrapper<Region> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Region::getCode, city.getId());
        if (regionMapper.selectOne(queryWrapper) != null) {
            throw new BusinessException(ResultCode.REGION_CODE_EXISTS,HttpStatus.CONFLICT);
        }
        Region region = RegionConvert.cityToEntity(city, createId);
        regionMapper.insert(region);
        return RegionConvert.EntityToResponse(region);
    }

    //根据地区名获取地区信息业务处理
    @Override
    public RegionCommonResponseDTO getRegion(RegionCreateCommandDTO commandDTO) {
        //构建查询条件
        LambdaQueryWrapper<Region> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(Region::getName, commandDTO.getName())
                .eq(Region::isDeleted, false);
        Region region = regionMapper.selectOne(queryWrapper);
        if (region == null){
            throw new BusinessException(ResultCode.REGION_NOT_FOUND,HttpStatus.NOT_FOUND);
        }

        return RegionConvert.EntityToResponse(region);
    }

    //获取地区列表
    @Override
    public PageResponseDTO<RegionCommonResponseDTO> getRegionList(RegionQueryCommandDTO commandDTO) {
        // 1. 构建 MyBatis-Plus 分页对象
        Page<Region> page = new Page<>(commandDTO.getPageNum(), commandDTO.getPageSize());
        // 2.构建查询条件
        QueryWrapper<Region> queryWrapper = new QueryWrapper<>();
        // 模糊查询
        if (StrUtil.isNotBlank(commandDTO.getKeyword())){
            queryWrapper.like("name", commandDTO.getKeyword());
        }
        // 类型查询
        if (StrUtil.isNotBlank(commandDTO.getLandType())){
            queryWrapper.eq("land_type", commandDTO.getLandType());
        }
        // 排序查询
        if (StrUtil.isNotBlank(commandDTO.getSortField())){
            boolean isAsc = "ASC".equalsIgnoreCase(commandDTO.getSortOrder());
            queryWrapper.orderBy(true,isAsc,StrUtil.toUnderlineCase(commandDTO.getSortField()));
        }else {
            // 默认按创建时间倒序
            queryWrapper.orderByDesc("created_at");
        }
        queryWrapper.eq("is_deleted", false);
        // 3.执行查询
        Page<Region> regionPage = regionMapper.selectPage(page, queryWrapper);
        if (regionPage.getRecords() == null || regionPage.getRecords().isEmpty()){
            throw new BusinessException(ResultCode.REGION_LIST_EMPTY,HttpStatus.NOT_FOUND);
        }
        List<RegionCommonResponseDTO> regionList = regionPage.getRecords().stream()
                .map(RegionConvert::EntityToResponse)
                .toList();
        return new PageResponseDTO<>(regionList, regionPage.getTotal(), commandDTO.getPageNum(), commandDTO.getPageSize());
    }

    //更新地区
    @Override
    public void updateRegion(RegionUpdateCommandDTO commandDTO){
        //构建查询条件
        LambdaQueryWrapper<Region> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Region::getCode, commandDTO.getCode())
                .eq(Region::isDeleted, false);
        Region region = regionMapper.selectOne(queryWrapper);
        if (region == null){
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
        //更新地区信息
        //1.更新地区名称
        if (StrUtil.isNotBlank(commandDTO.getName())){
            region.setName(commandDTO.getName());
        }
        //2.更新地区类型
        if (StrUtil.isNotBlank(commandDTO.getRegionType())){
            if (!commandDTO.getRegionType().equals("administrative") && !commandDTO.getRegionType().equals("monitor_point")){
                throw new BusinessException(ResultCode.REGION_TYPE_INVALID);
            }
            region.setRegionType(commandDTO.getRegionType());
        }
        //3.更新地区陆地类型
        if (StrUtil.isNotBlank(commandDTO.getLandType())){
            if (!RegionLandType.isValid(commandDTO.getLandType())) {
                throw new BusinessException(ResultCode.LAND_TYPE_INVALID);
            }
            region.setLandType(commandDTO.getLandType());
        }
        //4.更新地区纬度
        if (StrUtil.isNotBlank(commandDTO.getLat())){
            region.setLatitude(new BigDecimal(commandDTO.getLat()));
        }
        //5.更新地区经度
        if (StrUtil.isNotBlank(commandDTO.getLon())){
            region.setLongitude(new BigDecimal(commandDTO.getLon()));
        }
        //6.更新地区海拔
        if (StrUtil.isNotBlank(commandDTO.getElevation())){
            region.setElevation(new BigDecimal(commandDTO.getElevation()));
        }
        regionMapper.updateById(region);
    }

    //软删除地区
    @Override
    public void deleteRegion(Long regionId) {
        Region region = regionMapper.selectById(regionId);
        if (region == null){
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
        region.setDeleted(true);
        region.setDeletedAt(OffsetDateTime.now());
        regionMapper.updateById(region);
    }

    //通用方法
    //获取所有地区列表
    @Override
    public List<Region> list() {
        // 必须过滤软删：定时任务会遍历该列表，已删除区域不应再被拉取天气/生成预警
        return regionMapper.selectList(new LambdaQueryWrapper<Region>()
                .eq(Region::isDeleted, false));
    }

    @Override
    public Region getRegionById(Long id) {
        // selectById 无法附加软删条件，改为条件查询；已删除区域视为不存在
        return regionMapper.selectOne(new LambdaQueryWrapper<Region>()
                .eq(Region::getId, id)
                .eq(Region::isDeleted, false));
    }
}
