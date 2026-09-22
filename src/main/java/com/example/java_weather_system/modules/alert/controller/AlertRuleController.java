package com.example.java_weather_system.modules.alert.controller;


import com.example.java_weather_system.modules.alert.DTO.alertRule.command.AlertRuleCreateCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRule.command.AlertRuleQueryCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRule.command.AlertRuleUpdateCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRule.response.AlertRuleResponseDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.alert.service.AlertRuleService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/alert-rules")
@PreAuthorize("hasRole('ROLE_admin')")
public class AlertRuleController {
    @Resource
    private AlertRuleService alertRuleService;

    //创建警报规则
    @PostMapping
    public Result<AlertRuleResponseDTO> createAlertRule(@Valid @RequestBody AlertRuleCreateCommandDTO commandDTO) {
        AlertRuleResponseDTO result = alertRuleService.createAlertRule(commandDTO);
        return Result.success(result);
    }

    //分页查询警报规则
    @GetMapping
    public Result<PageResponseDTO<AlertRuleResponseDTO>> queryAlertRules(@Valid AlertRuleQueryCommandDTO commandDTO) {
        PageResponseDTO<AlertRuleResponseDTO> result = alertRuleService.queryRules(commandDTO);
        return Result.success(result);
    }
    //根据id查询警报规则
    @GetMapping("/{id}")
    public Result<AlertRuleResponseDTO> getAlertRule(@PathVariable Long id) {
        AlertRuleResponseDTO result = alertRuleService.getRule(id);
        return Result.success(result);
    }

    //更新警报规则
    @PutMapping("/{id}")
    public Result<AlertRuleResponseDTO> updateAlertRule(
            @PathVariable Long id,
            @Valid @RequestBody AlertRuleUpdateCommandDTO commandDTO
    ) {
        AlertRuleResponseDTO result = alertRuleService.updateRule(id, commandDTO);
        return Result.success(result);
    }

    //删除警报规则
    @DeleteMapping("/{id}")
    public Result<Void> deleteAlertRule(@PathVariable Long id) {
        alertRuleService.deleteRule(id);
        return Result.success();
    }

    //启用或禁用警报规则
    @PutMapping("/{id}/toggle")
    public Result<AlertRuleResponseDTO> toggleAlertRule(@PathVariable Long id) {
        AlertRuleResponseDTO result = alertRuleService.toggleRule(id);
        return Result.success(result);
    }
}
