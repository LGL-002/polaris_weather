package com.example.java_weather_system.modules.alert.controller;

import com.example.java_weather_system.modules.alert.DTO.alertRecords.command.AlertRecordsQueryCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRecords.response.AlertRecordsResponseDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.alert.service.AlertRecordsService;
import com.example.java_weather_system.modules.alert.task.AlertRecordsTask;
import com.example.java_weather_system.common.response.Result;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
}
