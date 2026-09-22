package com.example.java_weather_system.modules.weather.convert;

import com.example.java_weather_system.common.DTO.ValueUnitDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.AstroResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.DailyForecastResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.PeriodForecastResponseDTO;
import com.example.java_weather_system.modules.weather.entity.WeatherForecast;

import java.math.BigDecimal;
import java.util.List;

public class WeatherForecastConvert {

    // ============================================================
    // 1. API 响应 → Entity（存数据库）
    // ============================================================

    /**
     * 将和风天气 API 返回的单天数据转换为 WeatherForecast 实体
     *
     * @param regionId 区域 ID
     * @param day      API 返回的单天预报数据
     * @return WeatherForecast 实体
     */
    public static WeatherForecast toEntity(Long regionId, DailyForecastResponseDTO day) {
        return WeatherForecast.builder()
                .regionId(regionId)
                .forecastDate(day.getForecastStartTime().toLocalDate())
                .forecastStartTime(day.getForecastStartTime())
                .forecastEndTime(day.getForecastEndTime())
                //整日汇总
                .tempMax(day.getTempMax().getValue())
                .tempMin(day.getTempMin().getValue())
                .tempAvg(day.getTempAvg().getValue())
                .uvIndexMax(day.getUvIndexMax())
                //天文数据
                .sunrise(day.getAstro().getSunrise())
                .sunset(day.getAstro().getSunset())
                .moonrise(day.getAstro().getMoonrise())
                .moonset(day.getAstro().getMoonset())
                .moonPhase(day.getAstro().getMoonPhase())
                //时段预报
                //白天
                .daytimeStart(day.getDaytime().getStartTime())
                .daytimeEnd(day.getDaytime().getEndTime())
                .daytimeConditionText(day.getDaytime().getCondition().getText())
                .daytimeConditionCode(day.getDaytime().getCondition().getCode())
                .daytimeTempMax(day.getDaytime().getTempMax().getValue())
                .daytimeTempMin(day.getDaytime().getTempMin().getValue())
                .daytimeWindDegree(day.getDaytime().getWind().getDirection().getDegree())
                .daytimeWindCompass(day.getDaytime().getWind().getDirection().getCompass())
                .daytimeWindSpeed(day.getDaytime().getWind().getSpeed().getValue())
                .daytimeWindScale(day.getDaytime().getWind().getScale())
                .daytimeWindGustMax(day.getDaytime().getWindGustMax().getValue())
                .daytimePrecipAmount(day.getDaytime().getPrecipitation().getAmount().getValue())
                .daytimePrecipType(day.getDaytime().getPrecipitation().getType())
                .daytimePrecipProbability(day.getDaytime().getPrecipitation().getProbability())
                .daytimeCloudCover(day.getDaytime().getCloudCover())
                .daytimeHumidity(day.getDaytime().getHumidity())
                //夜晚
                .nighttimeStart(day.getNighttime().getStartTime())
                .nighttimeEnd(day.getNighttime().getEndTime())
                .nighttimeConditionText(day.getNighttime().getCondition().getText())
                .nighttimeConditionCode(day.getNighttime().getCondition().getCode())
                .nighttimeTempMax(day.getNighttime().getTempMax().getValue())
                .nighttimeTempMin(day.getNighttime().getTempMin().getValue())
                .nighttimeWindDegree(day.getNighttime().getWind().getDirection().getDegree())
                .nighttimeWindCompass(day.getNighttime().getWind().getDirection().getCompass())
                .nighttimeWindSpeed(day.getNighttime().getWind().getSpeed().getValue())
                .nighttimeWindScale(day.getNighttime().getWind().getScale())
                .nighttimeWindGustMax(day.getNighttime().getWindGustMax().getValue())
                .nighttimePrecipAmount(day.getNighttime().getPrecipitation().getAmount().getValue())
                .nighttimePrecipType(day.getNighttime().getPrecipitation().getType())
                .nighttimePrecipProbability(day.getNighttime().getPrecipitation().getProbability())
                .nighttimeCloudCover(day.getNighttime().getCloudCover())
                .nighttimeHumidity(day.getNighttime().getHumidity())
                .build();

    }
    /**
     * 批量转换：API 响应列表 → Entity 列表
     */
    public static List<WeatherForecast> toEntityList(Long regionId, List<DailyForecastResponseDTO> dayList) {
        if (dayList == null || dayList.isEmpty()){
            return List.of();
        }
        return dayList.stream()
                .map(day -> toEntity(regionId, day))
                .toList();
    }

    /**
     * 将 WeatherForecast 实体转换为 DailyForecastResponse DTO
     */
    public static DailyForecastResponseDTO EntityToDailyForecastResponseDTO(WeatherForecast entity) {
        return DailyForecastResponseDTO.builder()
                .forecastStartTime(entity.getForecastStartTime())
                .forecastEndTime(entity.getForecastEndTime())
                // ✅ 使用 ValueUnitDTO 包装
                .tempMax(toValueUnit(entity.getTempMax()))
                .tempMin(toValueUnit(entity.getTempMin()))
                .tempAvg(toValueUnit(entity.getTempAvg()))
                .uvIndexMax(entity.getUvIndexMax())
                .astro(EntityToAstroResponseDTO(entity))
                .daytime(EntityToPeriodForecastResponseDTO(entity, true))
                .nighttime(EntityToPeriodForecastResponseDTO(entity, false))
                .build();
    }

    /**
     * 批量转换：Entity 列表 → DailyForecastResponse 列表
     */
    public static List<DailyForecastResponseDTO> entityListToDailyForecastResponseDTOList(List<WeatherForecast> entityList) {
        if (entityList == null || entityList.isEmpty()) {
            return null;
        }
        return entityList.stream()
                .map(WeatherForecastConvert::EntityToDailyForecastResponseDTO)
                .toList();
    }



    // ============================================================
    // 3. 内部辅助转换方法
    // ============================================================

    /**
     * 转换天文数据
     */
    private static AstroResponseDTO EntityToAstroResponseDTO(WeatherForecast entity) {
        return AstroResponseDTO.builder()
                .sunrise(entity.getSunrise())
                .sunset(entity.getSunset())
                .moonrise(entity.getMoonrise())
                .moonset(entity.getMoonset())
                .moonPhase(entity.getMoonPhase())
                .build();
    }
    /**
     * 转换时段预报（白天或夜间）
     *
     * @param entity  预报实体
     * @param isDay   true=白天，false=夜间
     */
    private static PeriodForecastResponseDTO EntityToPeriodForecastResponseDTO(WeatherForecast entity, boolean isDay) {
        if (isDay){
            return PeriodForecastResponseDTO.builder()
                    .startTime(entity.getDaytimeStart())
                    .endTime(entity.getDaytimeEnd())
                    .condition(PeriodForecastResponseDTO.ConditionDTO.builder()
                            .text(entity.getDaytimeConditionText())
                            .code(entity.getDaytimeConditionCode())
                            .build())
                    .tempMax(toValueUnit(entity.getDaytimeTempMax()))
                    .tempMin(toValueUnit(entity.getDaytimeTempMin()))
                    .wind(PeriodForecastResponseDTO.WindDTO.builder()
                            .direction(PeriodForecastResponseDTO.WindDirectionDTO.builder()
                                    .degree(entity.getDaytimeWindDegree())
                                    .compass(entity.getDaytimeWindCompass())
                                    .build())
                            .speed(toValueUnit(entity.getDaytimeWindSpeed()))
                            .scale(entity.getDaytimeWindScale())
                            .build())
                    .windGustMax(toValueUnit(entity.getDaytimeWindGustMax()))
                    .precipitation(PeriodForecastResponseDTO.PrecipitationDTO.builder()
                            .amount(toValueUnit(entity.getDaytimePrecipAmount()))
                            .probability(entity.getDaytimePrecipProbability())
                            .type(entity.getDaytimePrecipType())
                            .build())
                    .cloudCover(entity.getDaytimeCloudCover())
                    .humidity(entity.getDaytimeHumidity())
                    .build();
        }else{
            return PeriodForecastResponseDTO.builder()
                    .startTime(entity.getNighttimeStart())
                    .endTime(entity.getNighttimeEnd())
                    .condition(PeriodForecastResponseDTO.ConditionDTO.builder()
                            .text(entity.getNighttimeConditionText())
                            .code(entity.getNighttimeConditionCode())
                            .build())
                    .tempMax(toValueUnit(entity.getNighttimeTempMax()))
                    .tempMin(toValueUnit(entity.getNighttimeTempMin()))
                    .wind(PeriodForecastResponseDTO.WindDTO.builder()
                            .direction(PeriodForecastResponseDTO.WindDirectionDTO.builder()
                                    .degree(entity.getNighttimeWindDegree())
                                    .compass(entity.getNighttimeWindCompass())
                                    .build())
                            .speed(toValueUnit(entity.getNighttimeWindSpeed()))
                            .scale(entity.getNighttimeWindScale())
                            .build())
                    .windGustMax(toValueUnit(entity.getNighttimeWindGustMax()))
                    .precipitation(PeriodForecastResponseDTO.PrecipitationDTO.builder()
                            .amount(toValueUnit(entity.getNighttimePrecipAmount()))
                            .probability(entity.getNighttimePrecipProbability())
                            .type(entity.getNighttimePrecipType())
                            .build())
                    .cloudCover(entity.getNighttimeCloudCover())
                    .humidity(entity.getNighttimeHumidity())
                    .build();
        }
    }

    // 通用泛型方法：支持任意类型 + 自定义单位
    private static <T> ValueUnitDTO<T> toValueUnit(T value, String unit) {
        if (value == null) {
            return null;
        }
        return ValueUnitDTO.<T>builder()
                .value(value)
                .unit(unit)
                .build();
    }

    // 便捷方法：温度专用（默认 °C）
    private static ValueUnitDTO<BigDecimal> toValueUnit(BigDecimal value) {
        return toValueUnit(value, "°C");
    }
}
