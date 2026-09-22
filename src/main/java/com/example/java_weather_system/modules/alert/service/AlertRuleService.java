package com.example.java_weather_system.modules.alert.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.java_weather_system.modules.alert.DTO.alertRule.command.AlertRuleCreateCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRule.command.AlertRuleQueryCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRule.command.AlertRuleUpdateCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRule.response.AlertRuleResponseDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.alert.entity.AlertRule;

import java.util.List;

public interface AlertRuleService extends IService<AlertRule> {
    // 创建警报规则
    AlertRuleResponseDTO createAlertRule(AlertRuleCreateCommandDTO commandDTO);

    /**
     * 分页查询预警规则
     */
    PageResponseDTO<AlertRuleResponseDTO> queryRules(AlertRuleQueryCommandDTO commandDTO);

    /**
     * 查询预警规则详情
     */
    AlertRuleResponseDTO getRule(Long id);

    /**
     * 更新预警规则
     */
    AlertRuleResponseDTO updateRule(Long id, AlertRuleUpdateCommandDTO commandDTO);

    /**
     * 删除预警规则（物理删除）
     */
    void deleteRule(Long id);

    /**
     * 启用/禁用预警规则
     */
    AlertRuleResponseDTO toggleRule(Long id);

    /**
     * 获取所有启用的预警规则
     */
    List<AlertRule> listActiveRules();
}
