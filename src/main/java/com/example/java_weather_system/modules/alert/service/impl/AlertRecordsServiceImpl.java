package com.example.java_weather_system.modules.alert.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.java_weather_system.modules.alert.DTO.alertRecords.command.AlertRecordsQueryCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRecords.response.AlertRecordsResponseDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.alert.entity.AlertRecords;
import com.example.java_weather_system.modules.alert.entity.AlertRule;
import com.example.java_weather_system.modules.alert.enumClass.AlertStatus;
import com.example.java_weather_system.modules.alert.mapper.AlertRecordsMapper;
import com.example.java_weather_system.modules.alert.service.AlertEvaluator;
import com.example.java_weather_system.modules.alert.service.AlertRecordsService;
import com.example.java_weather_system.modules.alert.service.AlertRuleService;
import com.example.java_weather_system.modules.alert.convert.AlertRecordsConvert;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.modules.weather.entity.WeatherData;
import com.example.java_weather_system.modules.weather.service.WeatherDataService;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.common.util.CollectionUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AlertRecordsServiceImpl implements AlertRecordsService {

    @Resource
    private AlertRecordsMapper alertRecordMapper;
    @Resource
    private AlertRuleService alertRuleService;
    @Resource
    private RegionService regionService;
    @Resource
    private WeatherDataService weatherDataService;
    @Resource
    private AlertEvaluator alertEvaluator;

    // 保存报警记录
    @Override
    public void save(AlertRecords record) {
        alertRecordMapper.insert(record);
    }

    /**
     * 同区域 + 同规则是否已有 PENDING 记录。
     *
     * <p>用 count 而不是 selectOne：历史数据里可能存在多条未关闭记录
     * （去重逻辑上线前生成的），selectOne 会抛 TooManyResultsException。
     */
    @Override
    public boolean existsPending(Long regionId, Long alertRuleId) {
        if (regionId == null || alertRuleId == null) {
            return false;
        }
        Long count = alertRecordMapper.selectCount(new LambdaQueryWrapper<AlertRecords>()
                .eq(AlertRecords::getRegionId, regionId)
                .eq(AlertRecords::getAlertRuleId, alertRuleId)
                .eq(AlertRecords::getStatus, AlertStatus.PENDING.getCode()));
        return count != null && count > 0;
    }

    /**
     * 人工处理：只有 PENDING 可以处理，终态记录重复操作返回 60011，
     * 防止两个管理员同时处理造成处理人被覆盖。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolveManually(Long id, String remark, Long operatorUserId) {
        AlertRecords record = alertRecordMapper.selectById(id);
        if (record == null) {
            throw BusinessException.withMessageAndStatus(
                    ResultCode.ALERT_RECORD_NOT_EXIST,
                    "预警记录不存在: " + id,
                    HttpStatus.NOT_FOUND);
        }
        if (!AlertStatus.PENDING.getCode().equals(record.getStatus())) {
            throw BusinessException.withMessage(
                    ResultCode.ALERT_ALREADY_RESOLVED,
                    "该预警已处于【" + AlertStatus.labelOf(record.getStatus()) + "】状态，不能重复处理");
        }
        String finalRemark = (remark == null || remark.isBlank())
                ? "管理员人工处理，未填写备注"
                : remark.trim();
        closeRecord(record, AlertStatus.MANUAL_RESOLVED, operatorUserId, finalRemark);
    }

    /**
     * 恢复静默的判定口径与告警触发完全对称：
     * 同一条规则、同一份最新数据，matches 返回 true 表示仍在告警，false 表示已恢复。
     */
    @Override
    public int autoResolveRecoveredAlerts() {
        List<AlertRecords> pendingList = alertRecordMapper.selectList(
                new LambdaQueryWrapper<AlertRecords>()
                        .eq(AlertRecords::getStatus, AlertStatus.PENDING.getCode()));
        if (pendingList.isEmpty()) {
            return 0;
        }

        // 批量取规则，避免循环内单条查询造成 N+1；listByIds 前先判空（项目铁律）
        List<Long> ruleIds = pendingList.stream().map(AlertRecords::getAlertRuleId).distinct().toList();
        Map<Long, AlertRule> ruleMap = ruleIds.isEmpty()
                ? Map.of()
                : CollectionUtils.toMap(alertRuleService.listByIds(ruleIds), AlertRule::getId);

        int closed = 0;
        for (AlertRecords record : pendingList) {
            AlertRule rule = ruleMap.get(record.getAlertRuleId());
            // 规则被删时预警会被外键级联删除，理论上查不到；查到脏数据则跳过留给人工排查
            if (rule == null || rule.getThreshold() == null) {
                log.warn("预警记录【{}】关联规则缺失或阈值为空，跳过恢复判定", record.getId());
                continue;
            }
            WeatherData latest = weatherDataService.getLatestWeatherData(record.getRegionId());
            // 断数据不判恢复：无法证明事件已过，宁可继续挂起，由超时机制兜底
            if (latest == null) {
                continue;
            }
            Double currentValue = alertEvaluator.extractValue(latest, rule.getDataType());
            if (currentValue == null) {
                continue;
            }
            boolean stillTriggering = alertEvaluator.matches(
                    currentValue, rule.getOperator(), rule.getThreshold().doubleValue());
            if (stillTriggering) {
                continue;
            }

            String reason = "系统检测到最新" + alertEvaluator.displayNameOf(rule.getDataType())
                    + "已恢复至阈值安全侧，自动关闭";
            // resolved_by 留空：明确表达「系统行为」，与人工处理可审计区分
            closeRecord(record, AlertStatus.AUTO_RESOLVED, null, reason);
            closed++;
            log.info("预警记录【{}】实测值恢复，自动静默关闭", record.getId());
        }
        return closed;
    }

    /**
     * 超时静默用一条 UPDATE 完成，不在应用侧循环更新：
     * 待处理量大时避免大量往返 SQL，且条件全部走 status 索引。
     */
    @Override
    public int expirePendingAlerts(int expireHours) {
        if (expireHours <= 0) {
            log.warn("超时小时数配置非法（{}），本次跳过超时静默", expireHours);
            return 0;
        }
        OffsetDateTime cutoff = OffsetDateTime.now().minusHours(expireHours);
        LambdaUpdateWrapper<AlertRecords> wrapper = new LambdaUpdateWrapper<AlertRecords>()
                .eq(AlertRecords::getStatus, AlertStatus.PENDING.getCode())
                .lt(AlertRecords::getCreatedAt, cutoff)
                .set(AlertRecords::getStatus, AlertStatus.EXPIRED.getCode())
                .set(AlertRecords::getResolvedAt, OffsetDateTime.now())
                .set(AlertRecords::getResolveRemark,
                        "超过 " + expireHours + " 小时未处理，系统自动静默关闭");
        int rows = alertRecordMapper.update(null, wrapper);
        if (rows > 0) {
            log.info("超时静默关闭 {} 条 PENDING 预警（阈值 {} 小时）", rows, expireHours);
        }
        return rows;
    }

    // 分页查询报警记录
    @Override
    public PageResponseDTO<AlertRecordsResponseDTO> queryPage(AlertRecordsQueryCommandDTO query) {
        // status 入参白名单校验：拒绝非法状态字符串进入查询条件
        if (query.getStatus() != null && !AlertStatus.isValidCode(query.getStatus())) {
            throw BusinessException.withMessage(ResultCode.PARAM_ERROR,
                    "非法的预警状态值: " + query.getStatus());
        }

        // 创建分页对象
        Page<AlertRecords> page = new Page<>(query.getPageNum(), query.getPageSize());
        // 创建查询条件对象
        LambdaQueryWrapper<AlertRecords> wrapper = new LambdaQueryWrapper<>();
        // 添加查询条件
        if (query.getRegionId() != null) {
            wrapper.eq(AlertRecords::getRegionId, query.getRegionId());
        }
        if (query.getAlertRuleId() != null) {
            wrapper.eq(AlertRecords::getAlertRuleId, query.getAlertRuleId());
        }
        if (query.getIsResolved() != null) {
            // 旧前端布尔筛选翻译成状态机语义：true=非 PENDING，false=PENDING
            if (query.getIsResolved()) {
                wrapper.ne(AlertRecords::getStatus, AlertStatus.PENDING.getCode());
            } else {
                wrapper.eq(AlertRecords::getStatus, AlertStatus.PENDING.getCode());
            }
        }
        if (query.getStatus() != null) {
            wrapper.eq(AlertRecords::getStatus, query.getStatus());
        }
        if (query.getStartTime() != null) {
            wrapper.ge(AlertRecords::getCreatedAt, query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le(AlertRecords::getCreatedAt, query.getEndTime());
        }
        wrapper.orderByDesc(AlertRecords::getCreatedAt);
        // 执行分页查询
        Page<AlertRecords> recordsPage = alertRecordMapper.selectPage(page, wrapper);

        List<AlertRecords> records = recordsPage.getRecords();
        List<Long> regionIds = records.stream().map(AlertRecords::getRegionId).distinct().collect(Collectors.toList());
        List<Long> ruleIds = records.stream().map(AlertRecords::getAlertRuleId).distinct().collect(Collectors.toList());

        Map<Long, Region> regionMap = regionIds.isEmpty()
                ? Map.of()
                : CollectionUtils.toMap(regionService.listByIds(regionIds), Region::getId);
        Map<Long, AlertRule> ruleMap = ruleIds.isEmpty()
                ? Map.of()
                : CollectionUtils.toMap(alertRuleService.listByIds(ruleIds), AlertRule::getId);
        // 3. 转换（业务层传入三个实体）
        List<AlertRecordsResponseDTO> dtoList = records.stream()
                .map(record -> AlertRecordsConvert.ToResponseDTO(
                        record,
                        regionMap.get(record.getRegionId()),
                        ruleMap.get(record.getAlertRuleId())
                ))
                .collect(Collectors.toList());

        return new PageResponseDTO<>(dtoList, recordsPage.getTotal(), query.getPageNum(), query.getPageSize());
    }

    /**
     * 统一的状态关闭出口：人工与系统静默都走这里，保证四个字段一次性写齐，
     * 避免各处手写 update 漏填 resolved_at 造成状态与时间不一致。
     */
    private void closeRecord(AlertRecords record, AlertStatus targetStatus,
                             Long resolvedBy, String remark) {
        AlertRecords update = new AlertRecords();
        update.setId(record.getId());
        update.setStatus(targetStatus.getCode());
        update.setResolvedBy(resolvedBy);
        update.setResolvedAt(OffsetDateTime.now());
        update.setResolveRemark(remark);
        alertRecordMapper.updateById(update);
        // 同步内存对象，调用方若继续使用不会读到旧状态
        record.setStatus(targetStatus.getCode());
        record.setResolvedBy(resolvedBy);
        record.setResolvedAt(update.getResolvedAt());
        record.setResolveRemark(remark);
    }
}
