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



    /**
     * 执行一次预警检测。
     *
     * <p>定时任务与管理员手动触发共用此方法，保证两条入口的判定逻辑完全一致。
     *
     * @return 本次新生成的预警记录条数（异常时为 0）
     */
    public int detectAlert() {
        log.info("===== 开始执行定时任务：检测警报记录 =====");
        int created = 0;
        try {
            created = doDetect();
        } catch (Exception e) {
            // 定时任务内部必须吞掉异常：抛出去会打断调度线程，后续周期不再执行
            log.error("预警检测定时任务执行失败", e);
        }
        log.info("========== 预警检测定时任务结束，新增 {} 条 ==========", created);
        return created;
    }

    private int doDetect() {
        int created = 0;
        // 1.获取所有警报规则
        List<AlertRule> alertRules = alertRuleService.listActiveRules();
        if (alertRules.isEmpty()){
            log.info("没有启用的警报规则，不执行检测警报记录任务");
            return created;
        }
        // 2.获取所有地区
        List<Region> regions = regionService.list();
        if (regions.isEmpty()){
            log.info("没有地区数据，不执行检测警报记录任务");
            return created;
        }

        // 3.遍历规则和地区，检测警报记录
        for (AlertRule alertRule : alertRules){
            // 阈值缺失的规则无法判断，跳过。数据库虽然 NOT NULL，但规则可能是外部导入的脏数据
            if (alertRule.getThreshold() == null) {
                log.warn("预警规则【{}】阈值为空，跳过", alertRule.getRuleName());
                continue;
            }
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
                if (!trigger) {
                    continue;
                }

                // 去重：同区域 + 同规则已有未解决记录时不再重复生成，
                // 否则持续超阈值会每小时刷一条，运营处理后（is_resolved=true）才会再次告警
                if (alertRecordsService.existsUnresolved(region.getId(), alertRule.getId())) {
                    log.debug("区域【{}】规则【{}】已有未解决预警，跳过", region.getName(), alertRule.getRuleName());
                    continue;
                }

                AlertRecords record = AlertRecords.builder()
                        .regionId(region.getId())
                        .weatherDataId(latest.getId())
                        .alertRuleId(alertRule.getId())
                        .triggeredValue(BigDecimal.valueOf(currentValue))
                        .createdAt(OffsetDateTime.now())
                        .isResolved(false)
                        .build();
                alertRecordsService.save(record);
                created++;
                log.info("✅ 生成预警记录：区域【{}】，规则【{}】，触发值【{}】",
                        region.getName(), alertRule.getRuleName(), currentValue);
            }
        }
        return created;
    }

    //私有方法
    /**
     * 根据 dataType 从 WeatherDataEntity 中提取对应字段值。
     *
     * <p>每一项都要判空：气象数据字段允许为空（例如只测温度、不测降水的站点），
     * 直接 {@code .doubleValue()} 会抛 NPE，把整个定时任务打断。
     * 字段缺失时返回 null，由调用方跳过该区域。
     */
    private Double extractValueByDataType(WeatherData data, String dataType) {
        if (dataType == null) {
            return null;
        }
        BigDecimal value = switch (dataType) {
            case "temperature" -> data.getTemperature();
            case "precipitation" -> data.getPrecipitation();
            case "wind_speed" -> data.getWindSpeed();
            default -> null;
        };
        return value == null ? null : value.doubleValue();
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
