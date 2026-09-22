package com.example.java_weather_system.modules.weather.service.impl;

import com.example.java_weather_system.modules.weather.DTO.statistics.command.WeatherStatisticsCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.statistics.response.DailyStatisticsResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.statistics.response.MonthlyStatisticsResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.statistics.response.WeatherStatisticsResponseDTO;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.modules.region.mapper.RegionMapper;
import com.example.java_weather_system.modules.weather.mapper.WeatherDataMapper;
import com.example.java_weather_system.modules.weather.service.WeatherStatisticsService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class WeatherStatisticsServiceImpl implements WeatherStatisticsService {
    @Resource
    private RegionMapper regionMapper;

    @Resource
    private WeatherDataMapper weatherDataMapper;

    /**
     * 获取天气统计信息
     */
    @Override
    public WeatherStatisticsResponseDTO getStatistics(WeatherStatisticsCommandDTO commandDTO) {
        //查询区域
        Region region = regionMapper.selectById(commandDTO.getRegionId());
        if (region == null){
            throw new BusinessException(ResultCode.REGION_NOT_EXIST);
        }

        //默认时间范围
        LocalDate endDate = commandDTO.getEndDate() != null ? commandDTO.getEndDate() : LocalDate.now();
        LocalDate startDate = commandDTO.getStartDate() != null ? commandDTO.getStartDate() : endDate.minusDays(30);

        System.out.println("startDate: " + startDate + ", endDate: " + endDate);
        if ("monthly".equals(commandDTO.getGroupBy())){
            List<MonthlyStatisticsResponseDTO> monthlyStats = getMonthlyStats(commandDTO.getRegionId(), startDate, endDate);
            System.out.println("Monthly Stats Result: " + monthlyStats);
            return WeatherStatisticsResponseDTO.builder()
                    .regionId(region.getId())
                    .regionName(region.getName())
                    .groupBy(commandDTO.getGroupBy())
                    .metric(commandDTO.getMetric())
                    .statType(commandDTO.getStatType())
                    .statistics(monthlyStats)
                    .build();
        }else {
            List<DailyStatisticsResponseDTO> dailyStats = getDailyStats(commandDTO.getRegionId(), startDate, endDate);
            System.out.println("Daily Stats Result: " + dailyStats);
            return WeatherStatisticsResponseDTO.builder()
                    .regionId(region.getId())
                    .regionName(region.getName())
                    .groupBy(commandDTO.getGroupBy())
                    .metric(commandDTO.getMetric())
                    .statType(commandDTO.getStatType())
                    .statistics(dailyStats)
                    .build();
        }
    }

    //私有方法
    private List<DailyStatisticsResponseDTO> getDailyStats(Long regionId, LocalDate startDate, LocalDate endDate){
        List<Map<String,Object>> result = weatherDataMapper.getDailyStatistics(regionId,startDate,endDate);
        System.out.println("Daily Stats Result: " + result);
        return result.stream()
                .map(this::toDailyStats)
                .collect(Collectors.toList());
    }

    private List<MonthlyStatisticsResponseDTO> getMonthlyStats(Long regionId, LocalDate startDate, LocalDate endDate){
        List<Map<String,Object>> result = weatherDataMapper.getMonthlyStatistics(regionId,startDate,endDate);
        return result.stream()
                .map(this::toMonthlyStats)
                .toList();
    }

    private DailyStatisticsResponseDTO toDailyStats(Map<String, Object> row) {
        // 安全获取 dataCount，如果为 null 则设为 0
        Number dataCountNum = (Number) row.get("dataCount");
        int dataCount = dataCountNum != null ? dataCountNum.intValue() : 0;

        return DailyStatisticsResponseDTO.builder()
                .date(((java.sql.Date) row.get("date")).toLocalDate())
                .avgTemperature((BigDecimal) row.get("avg_temperature"))
                .maxTemperature((BigDecimal) row.get("max_temperature"))
                .minTemperature((BigDecimal) row.get("min_temperature"))
                .avgHumidity((BigDecimal) row.get("avg_humidity"))
                .avgWindSpeed((BigDecimal) row.get("avg_wind_speed"))
                .totalPrecipitation((BigDecimal) row.get("total_precipitation"))
                .dataCount(dataCount)
                .build();
    }

    private MonthlyStatisticsResponseDTO toMonthlyStats(Map<String, Object> row) {
        Number dataCountNum = (Number) row.get("dataCount");
        int dataCount = dataCountNum != null ? dataCountNum.intValue() : 0;

        return MonthlyStatisticsResponseDTO.builder()
                .year(((Number) row.get("year")).intValue())
                .month(((Number) row.get("month")).intValue())
                .avgTemperature((BigDecimal) row.get("avg_temperature"))
                .maxTemperature((BigDecimal) row.get("max_temperature"))
                .minTemperature((BigDecimal) row.get("min_temperature"))
                .avgHumidity((BigDecimal) row.get("avg_humidity"))
                .avgWindSpeed((BigDecimal) row.get("avg_wind_speed"))
                .totalPrecipitation((BigDecimal) row.get("total_precipitation"))
                .dataCount(dataCount)
                .build();
    }
}
