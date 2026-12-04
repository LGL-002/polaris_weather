package com.example.java_weather_system.modules.alert.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.java_weather_system.modules.alert.DTO.alertRecords.command.AlertRecordsQueryCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRecords.response.AlertRecordsResponseDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.alert.entity.AlertRecords;
import com.example.java_weather_system.modules.alert.entity.AlertRule;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.alert.mapper.AlertRecordsMapper;
import com.example.java_weather_system.modules.alert.service.AlertRecordsService;
import com.example.java_weather_system.modules.alert.service.AlertRuleService;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.modules.alert.convert.AlertRecordsConvert;
import com.example.java_weather_system.common.util.CollectionUtils;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AlertRecordsServiceImpl implements AlertRecordsService {

    @Resource
    private AlertRecordsMapper alertRecordMapper;
    @Resource
    private AlertRuleService alertRuleService;
    @Resource
    private RegionService regionService;


    // 保存报警记录
    @Override
    public void save(AlertRecords record) {
        alertRecordMapper.insert(record);
    }

    /**
     * 同区域 + 同规则是否已有未解决记录。
     *
     * <p>用 count 而不是 selectOne：历史数据里可能存在多条未解决记录
     * （去重逻辑上线前生成的），selectOne 会抛 TooManyResultsException。
     */
    @Override
    public boolean existsUnresolved(Long regionId, Long alertRuleId) {
        if (regionId == null || alertRuleId == null) {
            return false;
        }
        Long count = alertRecordMapper.selectCount(new LambdaQueryWrapper<AlertRecords>()
                .eq(AlertRecords::getRegionId, regionId)
                .eq(AlertRecords::getAlertRuleId, alertRuleId)
                .eq(AlertRecords::getIsResolved, false));
        return count != null && count > 0;
    }

    // 分页查询报警记录
    @Override
    public PageResponseDTO<AlertRecordsResponseDTO> queryPage(AlertRecordsQueryCommandDTO query) {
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
            wrapper.eq(AlertRecords::getIsResolved, query.getIsResolved());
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
}
