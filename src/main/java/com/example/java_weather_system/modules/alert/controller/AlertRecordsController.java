package com.example.java_weather_system.modules.alert.controller;

import com.example.java_weather_system.modules.alert.DTO.alertRecords.command.AlertRecordsQueryCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRecords.command.AlertResolveCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRecords.response.AlertRecordsResponseDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.alert.service.AlertRecordsService;
import com.example.java_weather_system.modules.alert.task.AlertRecordsTask;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.security.SecurityUtils;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/alert-records")
public class AlertRecordsController {
    @Resource
    private AlertRecordsService alertRecordsService;

    @Resource
    private AlertRecordsTask alertRecordsTask;

    @GetMapping("/page")
    public Result<PageResponseDTO<AlertRecordsResponseDTO>> getPage(@Valid AlertRecordsQueryCommandDTO commandDTO) {
        PageResponseDTO<AlertRecordsResponseDTO> responseDTO = alertRecordsService.queryPage(commandDTO);
        return Result.success(responseDTO);
    }

    /**
     * 管理员手动执行一次预警检测（不等定时任务）。
     *
     * <p>直接复用定时任务同一份逻辑，避免手动入口与自动入口判定不一致。
     *
     * @return 本次新增的预警记录条数
     */
    @PostMapping("/detect")
    @PreAuthorize("hasRole('admin')")
    public Result<Integer> detectNow() {
        return Result.success(alertRecordsTask.detectAlert());
    }

    /**
     * 管理员人工处理预警：PENDING → MANUAL_RESOLVED。
     *
     * <p>处理人取当前登录管理员 ID 落库留痕；终态记录重复处理会被 Service 拦截。
     *
     * @param id         预警记录 ID，路径变量加数字正则防止与其他子路径冲突
     * @param commandDTO 处理备注（可选，最长 500 字）
     */
    @PostMapping("/{id:\\d+}/resolve")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> resolve(@PathVariable Long id,
                                @Valid @RequestBody(required = false) AlertResolveCommandDTO commandDTO) {
        Long operatorId = SecurityUtils.getCurrentUserId();
        String remark = commandDTO == null ? null : commandDTO.getRemark();
        alertRecordsService.resolveManually(id, remark, operatorId);
        return Result.success();
    }
}
