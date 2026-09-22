package com.example.java_weather_system.modules.alert.controller;

import com.example.java_weather_system.modules.alert.DTO.alertRecords.command.AlertRecordsQueryCommandDTO;
import com.example.java_weather_system.modules.alert.DTO.alertRecords.response.AlertRecordsResponseDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.alert.service.AlertRecordsService;
import com.example.java_weather_system.common.response.Result;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/alert-records")
public class AlertRecordsController {
    @Resource
    private AlertRecordsService alertRecordsService;
    @GetMapping("/page")
    public Result<PageResponseDTO<AlertRecordsResponseDTO>> getPage(@Valid AlertRecordsQueryCommandDTO commandDTO) {
        PageResponseDTO<AlertRecordsResponseDTO> responseDTO = alertRecordsService.queryPage(commandDTO);
        return Result.success(responseDTO);
    }

//    //手动触发预警监测
//    @GetMapping("/trigger")
//    public Result<AlertRecordsResponseDTO> trigger() {
//        AlertRecordsResponseDTO result = alertRecordsService.trigger();
//        return Result.success(result);
//    }
}
