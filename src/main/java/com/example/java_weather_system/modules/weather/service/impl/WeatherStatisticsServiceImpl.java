package com.example.java_weather_system.modules.weather.service.impl;

import com.example.java_weather_system.modules.weather.DTO.statistics.command.WeatherStatisticsCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.statistics.response.DailyStatisticsResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.statistics.response.MonthlyStatisticsResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.statistics.response.WeatherStatisticsResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.statistics.response.YearlyStatisticsResponseDTO;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.modules.region.mapper.RegionMapper;
import com.example.java_weather_system.modules.weather.mapper.WeatherDataMapper;
import com.example.java_weather_system.modules.weather.service.WeatherStatisticsService;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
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
            throw new BusinessException(ResultCode.REGION_NOT_EXIST, HttpStatus.NOT_FOUND);
        }

        //时间范围：不传则查询全部历史数据（null 由 Mapper 动态 SQL 跳过过滤条件）
        LocalDate endDate = commandDTO.getEndDate();
        LocalDate startDate = commandDTO.getStartDate();

        return switch (commandDTO.getGroupBy() == null ? "daily" : commandDTO.getGroupBy()) {
            case "monthly" -> WeatherStatisticsResponseDTO.builder()
                    .regionId(region.getId())
                    .regionName(region.getName())
                    .groupBy(commandDTO.getGroupBy())
                    .metric(commandDTO.getMetric())
                    .statType(commandDTO.getStatType())
                    .statistics(getMonthlyStats(commandDTO.getRegionId(), startDate, endDate))
                    .build();
            case "yearly" -> WeatherStatisticsResponseDTO.builder()
                    .regionId(region.getId())
                    .regionName(region.getName())
                    .groupBy(commandDTO.getGroupBy())
                    .metric(commandDTO.getMetric())
                    .statType(commandDTO.getStatType())
                    .statistics(getYearlyStats(commandDTO.getRegionId(), startDate, endDate))
                    .build();
            default -> WeatherStatisticsResponseDTO.builder()
                    .regionId(region.getId())
                    .regionName(region.getName())
                    .groupBy(commandDTO.getGroupBy())
                    .metric(commandDTO.getMetric())
                    .statType(commandDTO.getStatType())
                    .statistics(getDailyStats(commandDTO.getRegionId(), startDate, endDate))
                    .build();
        };
    }

    //私有方法
    private List<DailyStatisticsResponseDTO> getDailyStats(Long regionId, LocalDate startDate, LocalDate endDate){
        List<Map<String,Object>> result = weatherDataMapper.getDailyStatistics(regionId,startDate,endDate);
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

    private List<YearlyStatisticsResponseDTO> getYearlyStats(Long regionId, LocalDate startDate, LocalDate endDate){
        List<Map<String,Object>> result = weatherDataMapper.getYearlyStatistics(regionId,startDate,endDate);
        return result.stream()
                .map(this::toYearlyStats)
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

    private YearlyStatisticsResponseDTO toYearlyStats(Map<String, Object> row) {
        Number dataCountNum = (Number) row.get("dataCount");
        int dataCount = dataCountNum != null ? dataCountNum.intValue() : 0;

        return YearlyStatisticsResponseDTO.builder()
                .year(((Number) row.get("year")).intValue())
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
