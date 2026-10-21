package com.example.java_weather_system.modules.layer.service;

import com.example.java_weather_system.modules.boundary.entity.AdminBoundary;
import com.example.java_weather_system.modules.layer.DTO.command.LayerMetadataQueryCommandDTO;
import com.example.java_weather_system.modules.layer.DTO.response.LayerMetadataResponseDTO;
import com.example.java_weather_system.modules.raster.entity.RasterData;

import java.util.List;

/**
 * 图层元数据服务。
 */
public interface LayerMetadataService {

    /**
     * 查询所有可见图层。
     */
    List<LayerMetadataResponseDTO> listLayers(LayerMetadataQueryCommandDTO cmd);

    /**
     * 登记一个边界图层（上传边界时自动调用）。
     *
     * @param boundary 已入库的边界实体
     */
    void registerBoundaryLayer(AdminBoundary boundary);

    /**
     * 按 layerKey 软删除图层（删除边界时自动调用）。
     */
    void deleteByLayerKey(String layerKey);

    /**
     * 生成边界图层的 layerKey。
     * 约定格式：{@code polaris:boundary_{id}}。
     */
    String buildBoundaryLayerKey(Long boundaryId);

    /**
     * 新增或更新边界图层。
     *
     * <p>根据 layerKey 判断：
     * <ul>
     *     <li>不存在 → 新增</li>
     *     <li>已存在 → 更新</li>
     * </ul>
     */
    void upsertBoundaryLayer(AdminBoundary boundary);
    /**
     * 登记栅格图层到图层目录。
     */
    void registerRasterLayer(RasterData raster);
}
