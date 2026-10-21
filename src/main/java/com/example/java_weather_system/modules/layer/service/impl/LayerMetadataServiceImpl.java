package com.example.java_weather_system.modules.layer.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.java_weather_system.modules.boundary.entity.AdminBoundary;
import com.example.java_weather_system.modules.layer.DTO.command.LayerMetadataQueryCommandDTO;
import com.example.java_weather_system.modules.layer.DTO.response.LayerMetadataResponseDTO;
import com.example.java_weather_system.modules.layer.convert.LayerMetadataConvert;
import com.example.java_weather_system.modules.layer.entity.LayerMetadata;
import com.example.java_weather_system.modules.layer.mapper.LayerMetadataMapper;
import com.example.java_weather_system.modules.layer.service.LayerMetadataService;
import com.example.java_weather_system.modules.raster.entity.RasterData;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Service
public class LayerMetadataServiceImpl implements LayerMetadataService {

    /** 边界图层的 layerKey 前缀 */
    private static final String BOUNDARY_KEY_PREFIX = "polaris:boundary_";

    @Resource
    private LayerMetadataMapper layerMetadataMapper;

    // ==========================================================
    // 1. 查询图层列表
    // ==========================================================
    @Override
    public List<LayerMetadataResponseDTO> listLayers(LayerMetadataQueryCommandDTO cmd) {
        LambdaQueryWrapper<LayerMetadata> w = new LambdaQueryWrapper<>();
        w.eq(LayerMetadata::getIsDeleted, false)
                .eq(StrUtil.isNotBlank(cmd.getCategory()),
                        LayerMetadata::getCategory, cmd.getCategory())
                .eq(Boolean.TRUE.equals(cmd.getOnlyVisible()),
                        LayerMetadata::getDefaultVisible, true)
                .orderByDesc(LayerMetadata::getDisplayOrder)
                .orderByAsc(LayerMetadata::getId);

        List<LayerMetadata> list = layerMetadataMapper.selectList(w);

        log.debug("查询图层列表: category={}, onlyVisible={}, 共 {} 条",
                cmd.getCategory(), cmd.getOnlyVisible(), list.size());

        return list.stream()
                .map(LayerMetadataConvert::toResponseDTO)
                .toList();
    }

    // ==========================================================
    // 2. 登记边界图层
    // ==========================================================
    @Override
    public void registerBoundaryLayer(AdminBoundary boundary) {
        LayerMetadata meta = LayerMetadata.builder()
                .layerKey(buildBoundaryLayerKey(boundary.getId()))
                .displayName(boundary.getName())
                .description("行政边界：" + boundary.getName())
                .category("boundary")
                .layerType("vector")
                .sourceType("postgis")
                // 前端拉 GeoJSON 的接口地址
                .geojsonUrl("/admin-boundary/" + boundary.getId())
                // 空间范围
                .minLon(boundary.getMinLon())
                .minLat(boundary.getMinLat())
                .maxLon(boundary.getMaxLon())
                .maxLat(boundary.getMaxLat())
                // 显示配置
                .minZoom(0)
                .maxZoom(22)
                .displayOrder(100)          // 边界在所有底图之上
                .defaultOpacity(java.math.BigDecimal.ONE)
                .defaultVisible(true)
                // 业务关联
                .regionId(boundary.getRegionId())
                .build();

        layerMetadataMapper.insert(meta);

        log.info("已登记边界图层: layerKey={}, name={}",
                meta.getLayerKey(), meta.getDisplayName());
    }

    // ==========================================================
    // 3. 软删除图层
    // ==========================================================
    @Override
    public void deleteByLayerKey(String layerKey) {
        LambdaQueryWrapper<LayerMetadata> w = new LambdaQueryWrapper<>();
        w.eq(LayerMetadata::getLayerKey, layerKey)
                .eq(LayerMetadata::getIsDeleted, false);

        LayerMetadata update = new LayerMetadata();
        update.setIsDeleted(true);
        update.setDeletedAt(OffsetDateTime.now());

        int rows = layerMetadataMapper.update(update, w);
        log.info("图层软删除: layerKey={}, 影响行数={}", layerKey, rows);
    }

    @Override
    public String buildBoundaryLayerKey(Long boundaryId) {
        return BOUNDARY_KEY_PREFIX + boundaryId;
    }

    @Override
    public void upsertBoundaryLayer(AdminBoundary boundary) {
        String layerKey = buildBoundaryLayerKey(boundary.getId());

        LambdaQueryWrapper<LayerMetadata> w = new LambdaQueryWrapper<>();
        w.eq(LayerMetadata::getLayerKey, layerKey);
        LayerMetadata existing = layerMetadataMapper.selectOne(w);

        if (existing == null) {
            registerBoundaryLayer(boundary);
            return;
        }

        // 更新现有记录
        existing.setDisplayName(boundary.getName());
        existing.setDescription("行政边界：" + boundary.getName());
        existing.setMinLon(boundary.getMinLon());
        existing.setMinLat(boundary.getMinLat());
        existing.setMaxLon(boundary.getMaxLon());
        existing.setMaxLat(boundary.getMaxLat());
        existing.setRegionId(boundary.getRegionId());
        existing.setUpdatedAt(java.time.OffsetDateTime.now());

        layerMetadataMapper.updateById(existing);

        log.info("边界图层已更新: layerKey={}, name={}",
                layerKey, boundary.getName());
    }

    @Override
    public void registerRasterLayer(RasterData raster) {
        LayerMetadata meta = LayerMetadata.builder()
                .layerKey("polaris:raster_" + raster.getId())
                .displayName(raster.getName())
                .description("栅格数据：" + raster.getName())
                .category("imagery")
                .layerType("raster")
                .sourceType("geoserver")
                .workspace(raster.getWorkspace())
                .layerName(raster.getWorkspace() + ":" + raster.getLayerName())  // 前端用全名
                .wmsUrl(raster.getWmsUrl())
                .minLon(raster.getMinLon())
                .minLat(raster.getMinLat())
                .maxLon(raster.getMaxLon())
                .maxLat(raster.getMaxLat())
                .minZoom(0)
                .maxZoom(16)
                .displayOrder(10)                               // 栅格在底图之上、边界之下
                .defaultOpacity(new BigDecimal("0.7"))          // 半透明，不遮挡底图
                .defaultVisible(false)                          // 默认关闭，用户按需开启
                .regionId(raster.getRegionId())
                .build();

        layerMetadataMapper.insert(meta);

        log.info("已登记栅格图层: layerKey={}, layerName={}",
                meta.getLayerKey(), meta.getLayerName());
    }
}
