package com.example.java_weather_system.modules.weather.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.java_weather_system.modules.weather.DTO.forecast.command.WeatherForecastCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.DailyForecastResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.WeatherForecastResponseDTO;
import com.example.java_weather_system.infrastructure.qweather.QWeatherClient;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.weather.entity.WeatherForecast;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.modules.region.mapper.RegionMapper;
import com.example.java_weather_system.modules.weather.mapper.WeatherForecastMapper;
import com.example.java_weather_system.modules.weather.service.WeatherForecastService;
import com.example.java_weather_system.modules.weather.convert.WeatherForecastConvert;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;

@Service
public class WeatherForecastServiceImpl implements WeatherForecastService {
    @Resource
    private QWeatherClient qWeatherClient;
    @Resource
    private WeatherForecastMapper weatherForecastMapper;
    @Resource
    private RegionMapper regionMapper;

    /**
     * 获取天气预报（查询数据库，若无则调用 API 拉取）
     */
    @Override
    public WeatherForecastResponseDTO getForecast(WeatherForecastCommandDTO commandDTO) {
        Region region = regionMapper.selectById(commandDTO.getRegionId());
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }

        //获取当前时间(用于比较)
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        // 1.查询数据库(如果不存在天气预报,调用API获取)
        //构建查询条件(查询天气预报条数)
        LambdaQueryWrapper<WeatherForecast> countWrapper = new LambdaQueryWrapper<>();
        countWrapper.eq(WeatherForecast::getRegionId, commandDTO.getRegionId())
                .ge(WeatherForecast::getForecastDate, today);

        //执行查询
        Long count = weatherForecastMapper.selectCount(countWrapper);

        // 2. 如果数据库中没有数据，或数据不足，调用 API 拉取
        if (count == 0 || count < commandDTO.getDays()) {
            refreshForecast(commandDTO.getRegionId());
        }
        // 3. 查询最近 N 天的预报（按日期降序，取前 N 条）
        LambdaQueryWrapper<WeatherForecast> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(WeatherForecast::getRegionId, commandDTO.getRegionId())
                .ge(WeatherForecast::getForecastDate, today)
                .orderByDesc(WeatherForecast::getForecastDate)  // 最新在前
                .last("LIMIT " + commandDTO.getDays());         // 限制条数
        List<WeatherForecast> existing = weatherForecastMapper.selectList(queryWrapper);

        // 4. 反转成升序（从旧到新，便于前端展示）
        Collections.reverse(existing);
        List<DailyForecastResponseDTO> forecasts = WeatherForecastConvert.entityListToDailyForecastResponseDTOList(existing);

        return WeatherForecastResponseDTO.builder()
                .regionId(region.getId())
                .regionName(region.getName())
                .forecasts(forecasts)
                .build();
    }

    /**
     * 刷新天气预报（覆盖式更新）
     */
    @Override
    @Transactional
    public void refreshForecast(Long regionId){
        // 1.查询地区
        Region region = regionMapper.selectById(regionId);
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND,HttpStatus.NOT_FOUND);
        }

        // 2.调用API获取天气预报
        List<DailyForecastResponseDTO> forecasts = qWeatherClient.getWeatherForecast(
                region.getLatitude(),
                region.getLongitude(),
                10
        );
        // 转换成实体类
        List<WeatherForecast> forecastEntities = WeatherForecastConvert.toEntityList(regionId,forecasts);

        // 3.获取今天的日期(UTC,与数据库一致)
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        // 4. 删除该区域已今天及以后的预报数据（保留历史数据）
        LambdaQueryWrapper<WeatherForecast> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(WeatherForecast::getRegionId, regionId)
                .ge(WeatherForecast::getForecastDate, today);
        weatherForecastMapper.delete(deleteWrapper);

        // 保存到数据库
        if (!forecastEntities.isEmpty()){
            for (WeatherForecast entity : forecastEntities){
                weatherForecastMapper.insert(entity);
            }
        }
    }

    /**
     * 刷新所有地区的天气预报
     */
    @Override
    public void refreshAllForecasts() {
        return;
    }
}
