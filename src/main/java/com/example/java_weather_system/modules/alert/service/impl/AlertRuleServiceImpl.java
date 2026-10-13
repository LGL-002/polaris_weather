package com.example.java_weather_system.modules.alert.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.java_weather_system.modules.alert.DTO.alertRule.command.AlertRuleCreateCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRule.command.AlertRuleQueryCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRule.command.AlertRuleUpdateCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRule.response.AlertRuleResponseDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.alert.entity.AlertRule;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.modules.alert.mapper.AlertRuleMapper;
import com.example.java_weather_system.modules.alert.service.AlertRuleService;
import com.example.java_weather_system.modules.alert.convert.AlertRuleConvert;
import jakarta.annotation.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AlertRuleServiceImpl extends ServiceImpl<AlertRuleMapper, AlertRule> implements AlertRuleService {
    @Resource
    private AlertRuleMapper alertRuleMapper;

    // 创建警报规则
    @Override
    public AlertRuleResponseDTO createAlertRule(AlertRuleCreateCommandDTO commandDTO) {
        //构建查询条件
        LambdaQueryWrapper<AlertRule> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AlertRule::getDataType, commandDTO.getDataType())
                .eq(AlertRule::getOperator, commandDTO.getOperator())
                .eq(AlertRule::getThreshold, commandDTO.getThreshold());

        if (alertRuleMapper.selectCount(queryWrapper) > 0){
            throw new BusinessException(ResultCode.ALERT_RULE_EXISTS, HttpStatus.CONFLICT);
        }

        AlertRule alertRule = AlertRuleConvert.ToEntity(commandDTO);

        alertRuleMapper.insert(alertRule);
        return AlertRuleConvert.ToResponseDTO(alertRule);
    }

    //分页查询警报规则
    @Override
    public PageResponseDTO<AlertRuleResponseDTO> queryRules(AlertRuleQueryCommandDTO commandDTO) {
        // 1. 构建 MyBatis-Plus 分页对象
        Page<AlertRule> page = new Page<>(commandDTO.getPageNum(), commandDTO.getPageSize());
        QueryWrapper<AlertRule> queryWrapper = new QueryWrapper<>();
        // 2. 构建查询条件
        //预警名称匹配
        if (StrUtil.isNotBlank(commandDTO.getKeyword())){
            queryWrapper.like("rule_name", commandDTO.getKeyword());
        }
        //数据类型匹配
        if (StrUtil.isNotBlank(commandDTO.getDataType())){
            queryWrapper.eq("data_type", commandDTO.getDataType());
        }
        //预警等级匹配
        if (StrUtil.isNotBlank(commandDTO.getAlertLevel())){
            queryWrapper.eq("alert_level", commandDTO.getAlertLevel());
        }
        queryWrapper.orderByDesc("created_at");

        //执行查询
        Page<AlertRule> alertRulePage = alertRuleMapper.selectPage(page, queryWrapper);
        if (alertRulePage.getRecords() == null || alertRulePage.getRecords().isEmpty()){
            throw new BusinessException(ResultCode.ALERT_RULE_NOT_EXIST,HttpStatus.NOT_FOUND);
        }
        List<AlertRuleResponseDTO> alertRules = alertRulePage.getRecords().stream()
                .map(AlertRuleConvert::ToResponseDTO)
                .toList();
        return new PageResponseDTO<>(alertRules, alertRulePage.getTotal(), commandDTO.getPageNum(), commandDTO.getPageSize());
    }

    //查询警报规则详情
    @Override
    public AlertRuleResponseDTO getRule(Long id) {
        //构建查询条件
        LambdaQueryWrapper<AlertRule> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AlertRule::getId, id);
        AlertRule alertRule = alertRuleMapper.selectOne(queryWrapper);
        if (alertRule == null){
            throw new BusinessException(ResultCode.ALERT_RULE_NOT_EXIST,HttpStatus.NOT_FOUND);
        }
        return AlertRuleConvert.ToResponseDTO(alertRule);
    }

    //更新警报规则
    @Override
    public AlertRuleResponseDTO updateRule(Long id, AlertRuleUpdateCommandDTO commandDTO) {
        AlertRule alertRule = alertRuleMapper.selectById(id);
        if (alertRule == null){
            throw new BusinessException(ResultCode.ALERT_RULE_NOT_EXIST,HttpStatus.NOT_FOUND);
        }

        // 更新警报规则
        if (StrUtil.isNotBlank(commandDTO.getRuleName())){
            alertRule.setRuleName(commandDTO.getRuleName());
        }
        if (StrUtil.isNotBlank(commandDTO.getDataType())){
            alertRule.setDataType(commandDTO.getDataType());
        }
        if (StrUtil.isNotBlank(commandDTO.getOperator())){
            alertRule.setOperator(commandDTO.getOperator());
        }
        if (commandDTO.getThreshold() != null){
            alertRule.setThreshold(commandDTO.getThreshold());
        }
        if (StrUtil.isNotBlank(commandDTO.getAlertLevel())){
            alertRule.setAlertLevel(commandDTO.getAlertLevel());
        }
        if (StrUtil.isNotBlank(commandDTO.getDescription())){
            alertRule.setDescription(commandDTO.getDescription());
        }
        if (commandDTO.getIsActive() != null){
            alertRule.setIsActive(commandDTO.getIsActive());
        }
        alertRuleMapper.updateById(alertRule);
        return AlertRuleConvert.ToResponseDTO(alertRule);
    }

    //删除警报规则（物理删除）
    @Override
    public void deleteRule(Long id) {
        AlertRule alertRule = alertRuleMapper.selectById(id);
        if (alertRule == null){
            throw new BusinessException(ResultCode.ALERT_RULE_NOT_EXIST,HttpStatus.NOT_FOUND);
        }
        alertRuleMapper.deleteById(id);
    }

    //启用/禁用警报规则
    @Override
    public AlertRuleResponseDTO toggleRule(Long id) {
        AlertRule rule = alertRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ResultCode.ALERT_RULE_NOT_EXIST,HttpStatus.NOT_FOUND);
        }
        rule.setIsActive(!rule.getIsActive());
        alertRuleMapper.updateById(rule);
        return AlertRuleConvert.ToResponseDTO(rule);
    }

    //查询所有启用的警报规则
    @Override
    public List<AlertRule> listActiveRules() {
        //构建查询条件
        LambdaQueryWrapper<AlertRule> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AlertRule::getIsActive, true);
        return alertRuleMapper.selectList(queryWrapper);
    }
}
