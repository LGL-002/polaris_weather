package com.example.java_weather_system.modules.alert.task;

import com.example.java_weather_system.modules.alert.entity.AlertRecords;
import com.example.java_weather_system.modules.alert.entity.AlertRule;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.weather.entity.WeatherData;
import com.example.java_weather_system.modules.alert.service.AlertRecordsService;
import com.example.java_weather_system.modules.alert.service.AlertRuleService;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.modules.weather.service.WeatherDataService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Component
public class AlertRecordsTask {
    @Resource
    private AlertRecordsService alertRecordsService;
    @Resource
    private AlertRuleService alertRuleService;
    @Resource
    private RegionService regionService;
    @Resource
    private WeatherDataService weatherDataService;



    public void detectAlert() {
        log.info("===== 开始执行定时任务：检测警报记录 =====");
        // 1.获取所有警报规则
        List<AlertRule> alertRules = alertRuleService.listActiveRules();
        if (alertRules.isEmpty()){
            log.info("没有启用的警报规则，不执行检测警报记录任务");
            return;
        }
        // 2.获取所有地区
        List<Region> regions = regionService.list();
        if (regions.isEmpty()){
            log.info("没有地区数据，不执行检测警报记录任务");
            return;
        }

        // 3.遍历规则和地区，检测警报记录
        for (AlertRule alertRule : alertRules){
            for (Region region : regions){
                // 获取该区域最新一条气象数据
                WeatherData latest = weatherDataService.getLatestWeatherData(region.getId());
                if (latest == null) {
                    continue; // 该区域尚无数据，跳过
                }

                // 根据规则的数据类型提取对应的字段值
                Double currentValue = extractValueByDataType(latest, alertRule.getDataType());
                if (currentValue == null) {
                    continue;
                }

                // 判断是否触发警报
                boolean trigger = compareValue(currentValue, alertRule.getOperator(), alertRule.getThreshold().doubleValue());
                if (trigger) {
                    // 可选：为避免重复告警，可以检查最近一条未解决记录是否相同，这里简化：直接生成新记录
                    AlertRecords record = AlertRecords.builder()
                            .regionId(region.getId())
                            .weatherDataId(latest.getId())
                            .alertRuleId(alertRule.getId())
                            .triggeredValue(BigDecimal.valueOf(currentValue))
                            .createdAt(OffsetDateTime.now())
                            .isResolved(false)
                            .build();
                    alertRecordsService.save(record);
                    log.info("✅ 生成预警记录：区域【{}】，规则【{}】，触发值【{}】",
                            region.getName(), alertRule.getRuleName(), currentValue);
                }
            }
        }
        log.info("========== 预警检测定时任务结束 ==========");
    }

    //私有方法
    /**
     * 根据 dataType 从 WeatherDataEntity 中提取对应字段值
     */
    private Double extractValueByDataType(WeatherData data, String dataType) {
        return switch (dataType) {
            case "temperature" -> data.getTemperature().doubleValue();
            case "precipitation" -> data.getPrecipitation().doubleValue();
            case "wind_speed" -> data.getWindSpeed().doubleValue();
            default -> null;
        };
    }

    /**
     * 比较实际值与阈值（根据操作符）
     */
    private boolean compareValue(Double value, String operator, Double threshold) {
        if (value == null) return false;
        switch (operator) {
            case ">":  return value > threshold;
            case "<":  return value < threshold;
            case ">=": return value >= threshold;
            case "<=": return value <= threshold;
            case "=":  return value.equals(threshold);
            default:   return false;
        }
    }
}
