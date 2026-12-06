package com.example.java_weather_system.modules.alert.task;

import com.example.java_weather_system.config.AlertProperties;
import com.example.java_weather_system.modules.alert.entity.AlertRecords;
import com.example.java_weather_system.modules.alert.entity.AlertRule;
import com.example.java_weather_system.modules.alert.enumClass.AlertStatus;
import com.example.java_weather_system.modules.alert.service.AlertEvaluator;
import com.example.java_weather_system.modules.alert.service.AlertRecordsService;
import com.example.java_weather_system.modules.alert.service.AlertRuleService;
import com.example.java_weather_system.modules.notification.service.AlertNotificationService;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.modules.weather.entity.WeatherData;
import com.example.java_weather_system.modules.weather.service.WeatherDataService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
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
    @Resource
    private AlertEvaluator alertEvaluator;
    @Resource
    private AlertNotificationService alertNotificationService;
    @Resource
    private AlertProperties alertProperties;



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

    /**
     * 半点清理任务：恢复静默 + 超时静默。
     *
     * <p>放在每小时第 30 分钟，与整点的天气拉取/预警检测错开，避免两个任务
     * 同时争用数据库连接。两步相互独立，各自 try/catch，一步失败不影响另一步。
     */
    @Scheduled(cron = "0 30 * * * ?")
    public void autoCloseStaleAlerts() {
        log.info("===== 开始执行预警静默清理任务 =====");
        try {
            int recovered = alertRecordsService.autoResolveRecoveredAlerts();
            log.info("恢复静默关闭 {} 条预警", recovered);
        } catch (Exception e) {
            log.error("恢复静默扫描失败", e);
        }
        try {
            int expired = alertRecordsService.expirePendingAlerts(alertProperties.getExpireHours());
            log.info("超时静默关闭 {} 条预警", expired);
        } catch (Exception e) {
            log.error("超时静默扫描失败", e);
        }
        log.info("===== 预警静默清理任务结束 =====");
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

                // 根据规则的数据类型提取对应的字段值（判定逻辑统一走 AlertEvaluator，
                // 与恢复静默共用同一套口径，避免触发与恢复判定不一致）
                Double currentValue = alertEvaluator.extractValue(latest, alertRule.getDataType());
                if (currentValue == null) {
                    continue;
                }

                // 判断是否触发警报
                boolean trigger = alertEvaluator.matches(
                        currentValue, alertRule.getOperator(), alertRule.getThreshold().doubleValue());
                if (!trigger) {
                    continue;
                }

                // 去重：同区域 + 同规则已有 PENDING 记录时不再重复生成，
                // 否则持续超阈值会每小时刷一条；记录进入任何终态后才允许再次告警
                if (alertRecordsService.existsPending(region.getId(), alertRule.getId())) {
                    log.debug("区域【{}】规则【{}】已有待处理预警，跳过", region.getName(), alertRule.getRuleName());
                    continue;
                }

                AlertRecords record = AlertRecords.builder()
                        .regionId(region.getId())
                        .weatherDataId(latest.getId())
                        .alertRuleId(alertRule.getId())
                        .triggeredValue(BigDecimal.valueOf(currentValue))
                        .status(AlertStatus.PENDING.getCode())
                        .isResolved(false)
                        .build();
                alertRecordsService.save(record);
                created++;
                log.info("✅ 生成预警记录：区域【{}】，规则【{}】，触发值【{}】",
                        region.getName(), alertRule.getRuleName(), currentValue);

                // 广播给全体 active 管理员。通知是旁路能力：失败只记日志，
                // 不能因为一条通知写失败让整条预警检测链路报错
                try {
                    alertNotificationService.broadcast(record, region, alertRule);
                } catch (Exception e) {
                    log.error("预警广播失败，不影响预警主流程: recordId={}", record.getId(), e);
                }
            }
        }
        return created;
    }
}
