package com.example.java_weather_system.modules.layer.controller;

import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.layer.DTO.command.LayerMetadataQueryCommandDTO;
import com.example.java_weather_system.modules.layer.DTO.response.LayerMetadataResponseDTO;
import com.example.java_weather_system.modules.layer.service.LayerMetadataService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 图层目录接口。
 */
@RestController
@RequestMapping("/layers")
public class LayerController {

    @Resource
    private LayerMetadataService layerMetadataService;

    /**
     * 查询所有可加载的图层。
     *
     * <p>前端启动时调一次，遍历返回结果，根据 {@code sourceType}
     * 用不同的 OpenLayers source 加载。
     *
     * <pre>
     * GET /layers                         # 全部
     * GET /layers?category=boundary       # 只看边界
     * GET /layers?onlyVisible=true        # 只看默认显示
     * </pre>
     */
    @GetMapping
    public Result<List<LayerMetadataResponseDTO>> listLayers(
            @ModelAttribute LayerMetadataQueryCommandDTO cmd) {
        return Result.success(layerMetadataService.listLayers(cmd));
    }
}
