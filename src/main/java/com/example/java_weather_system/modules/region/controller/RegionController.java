package com.example.java_weather_system.modules.region.controller;

import com.example.java_weather_system.infrastructure.qweather.DTO.CityInfoDTO;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionCreateCommandDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionQueryCommandDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionSearchCommandDTO;
import com.example.java_weather_system.modules.region.DTO.command.RegionUpdateCommandDTO;
import com.example.java_weather_system.modules.region.DTO.response.RegionCommonResponseDTO;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.security.SecurityUtils;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/regions")
public class RegionController {
    @Resource
    private RegionService regionService;

    //城市搜索
    @PostMapping("/search")
    public Result<List<CityInfoDTO>> searchRegion(@Valid @RequestBody RegionSearchCommandDTO commandDTO){
        List<CityInfoDTO> response = regionService.searchRegion(commandDTO);
        return Result.success(response);
    }

    //创建地区
    @PostMapping("/add")
    @PreAuthorize("hasRole('ROLE_admin')")
    public Result<RegionCommonResponseDTO> createRegion(@Valid @RequestBody RegionCreateCommandDTO commandDTO){
        Long currentUserId = SecurityUtils.getCurrentUserId();
        RegionCommonResponseDTO response = regionService.createRegion(commandDTO,currentUserId);
        return Result.success(response);
    }

    //获取地区详情
    @GetMapping("/get")
    public Result<RegionCommonResponseDTO> getRegion(@Valid RegionCreateCommandDTO commandDTO){
        RegionCommonResponseDTO response = regionService.getRegion(commandDTO);
        return Result.success(response);
    }

    //获取地区类列表
    @GetMapping("/list")
    public Result<PageResponseDTO<RegionCommonResponseDTO>> getRegionList(@Valid RegionQueryCommandDTO commandDTO){
        PageResponseDTO<RegionCommonResponseDTO> response = regionService.getRegionList(commandDTO);
        return Result.success(response);
    }

    //更新地区
    @PostMapping("/update")
    @PreAuthorize("hasRole('ROLE_admin')")
    public Result<?> updateRegion(@Valid @RequestBody RegionUpdateCommandDTO commandDTO){
        regionService.updateRegion(commandDTO);
        return Result.success(ResultCode.UPDATED);
    }

    //软删除地区
    @DeleteMapping("/delete/{id}")
    @PreAuthorize("hasRole('ROLE_admin')")
    public Result<?> deleteRegion(@PathVariable Long id){
        regionService.deleteRegion(id);
        return Result.success();
    }
}
