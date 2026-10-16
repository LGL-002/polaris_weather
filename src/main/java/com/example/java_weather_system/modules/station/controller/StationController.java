package com.example.java_weather_system.modules.station.controller;

import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.station.DTO.command.StationCreateCommandDTO;
import com.example.java_weather_system.modules.station.DTO.command.StationQueryCommandDTO;
import com.example.java_weather_system.modules.station.DTO.command.StationUpdateCommandDTO;
import com.example.java_weather_system.modules.station.DTO.response.StationResponseDTO;
import com.example.java_weather_system.modules.station.service.StationService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/stations")
public class StationController {

    @Resource
    private StationService stationService;

    @PostMapping
    @PreAuthorize("hasRole('admin')")
    public Result<StationResponseDTO> create(
            @Valid @RequestBody StationCreateCommandDTO cmd) {
        return Result.success(stationService.create(cmd));
    }

    @PutMapping("/{id:\\d+}")
    @PreAuthorize("hasRole('admin')")
    public Result<StationResponseDTO> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody StationUpdateCommandDTO cmd) {
        return Result.success(stationService.update(id, cmd));
    }

    @GetMapping("/{id:\\d+}")
    public Result<StationResponseDTO> getById(@PathVariable("id") Long id) {
        return Result.success(stationService.getById(id));
    }

    @GetMapping
    public Result<List<StationResponseDTO>> list(
            @ModelAttribute StationQueryCommandDTO cmd) {
        return Result.success(stationService.list(cmd));
    }

    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> delete(@PathVariable("id") Long id) {
        stationService.delete(id);
        return Result.success();
    }

    /**
     * 导出所有启用采集点为 GeoJSON。
     *
     * <p>前端 OpenLayers 直接加载这个 URL。
     */
    @GetMapping(value = "/geojson", produces = "application/geo+json;charset=UTF-8")
    public String exportGeoJson() {
        return stationService.exportGeoJson();
    }
}