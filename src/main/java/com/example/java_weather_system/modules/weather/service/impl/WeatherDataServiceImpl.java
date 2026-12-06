package com.example.java_weather_system.modules.weather.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherDataLatestCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.command.WeatherDataQueryCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherDataCurrentResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherDataListResponseDTO;
import com.example.java_weather_system.infrastructure.qweather.QWeatherClient;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.weather.entity.WeatherData;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.modules.region.mapper.RegionMapper;
import com.example.java_weather_system.modules.weather.mapper.WeatherDataMapper;
import com.example.java_weather_system.modules.weather.service.WeatherDataService;
import com.example.java_weather_system.modules.weather.convert.WeatherDataConvert;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class WeatherDataServiceImpl implements WeatherDataService {
    @Resource
    private RegionMapper regionMapper;

    @Resource
    private WeatherDataMapper weatherDataMapper;

    @Resource
    private QWeatherClient qWeatherClient;

    // 实现保存指定区域实时天气数据的逻辑
    @Override
    public void saveCurrentWeather(Long regionId) {
        Region region = regionMapper.selectById(regionId);
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
        WeatherDataCurrentResponseDTO response = qWeatherClient.getCurrentWeather(region.getLatitude(), region.getLongitude());
        if (response == null){
            throw new BusinessException(ResultCode.WEATHER_DATA_NOT_EXIST, HttpStatus.NOT_FOUND);
        }
        WeatherData weatherData = WeatherDataConvert.ToEntity(response, regionId);
        weatherDataMapper.insert(weatherData);
    }

    // 实现保存所有区域实时天气数据的逻辑
    @Override
    public void saveAllCurrentWeather() {
        //查询全部区域
        List<Region> regions = regionMapper.selectList(null);
        int success = 0;
        int fail = 0;
        for (Region region : regions){
            try {
                saveCurrentWeather(region.getId());
                success++;
            } catch (Exception e) {
                // 单区域失败（含网络超时等非业务异常）只记失败、不抛出：
                // 原实现只捕获 BusinessException，但 QWeatherClient 把网络超时包装成
                // 普通 RuntimeException，会逃出循环导致其余区域全部跳过，且后续预警检测整轮不执行
                fail++;
                log.error("区域【{}】实时天气拉取失败: {}", region.getName(), e.getMessage(), e);
            }
            // 为避免API调用频率过高，每个区域间隔500ms
            try {
                Thread.sleep(500);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
        log.info("实时天气拉取完成，成功: {}，失败: {}", success, fail);
    }

    //根据地区名查询天气数据分页
    @Override
    public PageResponseDTO<WeatherDataListResponseDTO> getWeatherDataPage(
            WeatherDataQueryCommandDTO commandDTO
    ) {
        //查询地区
        Region region = regionMapper.selectById(commandDTO.getRegionId());
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
        // 1. 构建 MyBatis-Plus 分页对象
        Page<WeatherData> page = new Page<>(commandDTO.getPageNum(), commandDTO.getPageSize());
        // 2. 构建查询条件
        QueryWrapper<WeatherData> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("region_id", region.getId());
        // 时间段查询
        if (commandDTO.getStartTime() != null && commandDTO.getEndTime() != null){
            queryWrapper.between("created_at", commandDTO.getStartTime(), commandDTO.getEndTime());
        }
        //排序查询
        if (StrUtil.isNotBlank(commandDTO.getSortField())){
            boolean isAsc = "ASC".equalsIgnoreCase(commandDTO.getSortOrder());
            queryWrapper.orderBy(true,isAsc,StrUtil.toUnderlineCase(commandDTO.getSortField()));
        }else {
            // 默认按创建时间倒序
            queryWrapper.orderByDesc("created_at");
        }
        // 3. 执行分页查询
        Page<WeatherData> dataPage = weatherDataMapper.selectPage(page, queryWrapper);
        if (dataPage.getRecords() == null || dataPage.getRecords().isEmpty()){
            throw new BusinessException(ResultCode.WEATHER_REGION_EMPTY, HttpStatus.NOT_FOUND);
        }
        List<WeatherDataListResponseDTO> weatherDataList = dataPage.getRecords().stream()
                .map(WeatherDataConvert::ToResponseDTO)
                .peek(dto -> dto.setRegionName(region.getName()))
                .toList();
        return new PageResponseDTO<>(
                weatherDataList,
                dataPage.getTotal(),
                commandDTO.getPageNum(),
                commandDTO.getPageSize()
        );
    }

    //查询区域最新气象数据
    @Override
    public WeatherDataListResponseDTO getWeatherDataLatest(WeatherDataLatestCommandDTO commandDTO) {
        //查询地区
        Region region = regionMapper.selectById(commandDTO.getRegionId());
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
        WeatherData entity = weatherDataMapper.selectOne(
                new LambdaQueryWrapper<WeatherData>()
                        .eq(WeatherData::getRegionId, region.getId())
                        .orderByDesc(WeatherData::getCreatedAt)
                        .last("limit 1")
        );
        if (entity == null){
            throw new BusinessException(ResultCode.WEATHER_REGION_EMPTY, HttpStatus.NOT_FOUND);
        }
        WeatherDataListResponseDTO result = WeatherDataConvert.ToResponseDTO(entity);
        result.setRegionName(region.getName());
        return result;
    }

    //通用方法
    //获取地区最新数据
    public WeatherData getLatestWeatherData(Long regionId) {
        return weatherDataMapper.selectOne(
                new LambdaQueryWrapper<WeatherData>()
                        .eq(WeatherData::getRegionId, regionId)
                        .orderByDesc(WeatherData::getCreatedAt)
                        .last("limit 1")
        );
    }
}
