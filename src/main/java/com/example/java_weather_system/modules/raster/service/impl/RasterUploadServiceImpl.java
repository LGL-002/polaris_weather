package com.example.java_weather_system.modules.raster.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.infrastructure.filehandler.FileUploadService;
import com.example.java_weather_system.infrastructure.geoserver.GeoServerClient;
import com.example.java_weather_system.infrastructure.geoserver.GeoServerConfig;
import com.example.java_weather_system.modules.layer.service.LayerMetadataService;
import com.example.java_weather_system.modules.raster.DTO.command.RasterUploadCommandDTO;
import com.example.java_weather_system.modules.raster.DTO.response.RasterDataResponseDTO;
import com.example.java_weather_system.modules.raster.DTO.response.RasterUploadResponseDTO;
import com.example.java_weather_system.modules.raster.convert.RasterConvert;
import com.example.java_weather_system.modules.raster.entity.RasterData;
import com.example.java_weather_system.modules.raster.mapper.RasterDataMapper;
import com.example.java_weather_system.modules.raster.service.RasterUploadService;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.security.SecurityUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;


/**
 * 栅格上传服务实现。
 *
 * <p><b>完整流程</b>：
 * <pre>
 *   ① FileUploadService 落盘  → ./data/uploads/raster/{regionId}/{uuid}.tif
 *   ② 落库 PENDING 状态
 *   ③ 调 GeoServer REST 上传  → GeoServer data dir
 *   ④ 从 GeoServer 查询元数据（bbox / CRS / 宽高）
 *   ⑤ 更新记录为 PUBLISHED
 *   ⑥ 登记到 layer_metadata
 * </pre>
 *
 * <p><b>事务边界</b>：
 * <ul>
 *     <li>DB 操作在事务内</li>
 *     <li>磁盘存储、GeoServer 调用在事务外</li>
 *     <li>失败时 catch 内清理已产生的外部资源</li>
 * </ul>
 *
 * <p><b>为什么不做 GDAL 预处理？</b>
 * 最简版优先保证链路跑通。GeoServer 本身会在发布时做重投影
 * （如果请求的 CRS 与数据不一致），够用。真需要金字塔时再加。
 */
@Slf4j
@Service
public class RasterUploadServiceImpl implements RasterUploadService {

    @Resource
    private FileUploadService fileUploadService;

    @Resource
    private GeoServerClient geoServerClient;

    @Resource
    private GeoServerConfig geoServerConfig;

    @Resource
    private RegionService regionService;

    @Resource
    private RasterDataMapper rasterDataMapper;

    @Resource
    private LayerMetadataService layerMetadataService;

    @Resource
    private PlatformTransactionManager transactionManager;

    // ==========================================================
    // 上传主流程
    // ==========================================================

    @Override
    public RasterUploadResponseDTO upload(MultipartFile file,
                                        RasterUploadCommandDTO cmd) {
        // ---------- 1. 校验区域 ----------
        Region region = regionService.getRegionById(cmd.getRegionId());
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }

        // ---------- 2. 通用上传（校验 + 落盘），事务外 ----------
        FileUploadService.UploadResult result =
                fileUploadService.upload(file, "raster/" + cmd.getRegionId(),"geotiff");
        String storedPath = result.getStoredFile().getPath();

        // 事务模板：只包 DB 写；文件与 GeoServer 调用一律在事务外（铁律 5.2）
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        String workspace = geoServerConfig.getWorkspace();
        // 失败清理时需要这两个值，提前声明
        String storeName = null;
        Long rasterId = null;

        try {
            // ---------- 3. 幂等校验 + 落库 PENDING（独立事务，先提交才能失败后改状态） ----------
            final String pathForInsert = storedPath;
            rasterId = transactionTemplate.execute(status -> {
                if (existsPublished(cmd.getRegionId(), cmd.getDataType())) {
                    throw BusinessException.withMessage(ResultCode.PARAM_ERROR,
                            "该区域已存在 " + cmd.getDataType() + " 类型的栅格数据，请先删除");
                }
                RasterData entity = RasterData.builder()
                        .regionId(cmd.getRegionId())
                        .dataType(cmd.getDataType())
                        .name(cmd.getName())
                        .filePath(pathForInsert)
                        .fileHash(result.getStoredFile().getHash())
                        .uploadedBy(getCurrentUserId())
                        .status("PENDING")
                        .build();
                rasterDataMapper.insert(entity);
                return entity.getId();
            });

            final Long currentId = rasterId;
            log.info("栅格记录已创建: id={}, name={}, dataType={}, status=PENDING",
                    currentId, cmd.getName(), cmd.getDataType());

            // ---------- 4. 标记 PROCESSING（独立事务） ----------
            storeName = "raster_" + currentId;
            final String currentStoreName = storeName;
            transactionTemplate.executeWithoutResult(status ->
                    rasterDataMapper.updateStatus(currentId, "PROCESSING", null));

            // ---------- 5. 调用 GeoServer 上传 + 发布（事务外） ----------
            byte[] fileContent = fileUploadService.load(storedPath);
            geoServerClient.uploadCoverageStore(workspace, currentStoreName, fileContent);

            // 设置可读的title(GeoServer 后台显示用)
            geoServerClient.updateCoverageTitle(workspace, currentStoreName, currentStoreName, cmd.getName());

            // ---------- 6. 从 GeoServer 查询元数据（事务外） ----------
            Map<String, Object> coverageInfo =
                    geoServerClient.getCoverageInfo(workspace, currentStoreName, currentStoreName);

            // ---------- 7. 回填元数据 + PUBLISHED + 登记图层（同一事务） ----------
            RasterData published = transactionTemplate.execute(status -> {
                RasterData entity = rasterDataMapper.selectById(currentId);
                if (entity == null || Boolean.TRUE.equals(entity.getIsDeleted())) {
                    throw new BusinessException(ResultCode.RASTER_NOT_FOUND, HttpStatus.NOT_FOUND);
                }
                fillMetadata(entity, coverageInfo, workspace, currentStoreName, currentStoreName);
                entity.setStatus("PUBLISHED");
                rasterDataMapper.updateById(entity);
                layerMetadataService.registerRasterLayer(entity);
                return entity;
            });

            log.info("栅格发布成功: id={}, layer={}:{}", currentId, workspace, currentStoreName);
            return RasterConvert.toUploadResult(published);

        } catch (Exception e) {
            // ---------- 失败处理：外部资源与状态都要在独立事务/事务外收拾 ----------
            log.error("栅格上传失败: rasterId={}, path={}", rasterId, storedPath, e);

            // 7.1 独立事务把状态置为 FAILED（PENDING 插入本身失败时 rasterId 为空，跳过）
            if (rasterId != null) {
                final Long failedId = rasterId;
                try {
                    transactionTemplate.executeWithoutResult(status ->
                            rasterDataMapper.updateStatus(failedId, "FAILED", e.getMessage()));
                } catch (Exception ex) {
                    log.warn("更新栅格状态为 FAILED 失败: id={}", failedId, ex);
                }
            }

            // 7.2 尽力删除 GeoServer 上可能已创建的 CoverageStore（404 视为成功）
            if (storeName != null) {
                try {
                    geoServerClient.deleteCoverageStore(workspace, storeName);
                } catch (Exception ex) {
                    log.warn("GeoServer 残留图层清理失败，需人工处理: {}/{}",
                            workspace, storeName, ex);
                }
            }

            // 7.3 清理已落盘文件
            safeDeleteFile(storedPath);

            throw e;
        }
    }

    // ==========================================================
    // 辅助方法
    // ==========================================================

    /**
     * 判断同区域同类型是否已有 PUBLISHED 记录。
     */
    private boolean existsPublished(Long regionId, String dataType) {
        LambdaQueryWrapper<RasterData> w = new LambdaQueryWrapper<>();
        w.eq(RasterData::getRegionId, regionId)
                .eq(RasterData::getDataType, dataType)
                .eq(RasterData::getStatus, "PUBLISHED")
                .eq(RasterData::getIsDeleted, false);
        return rasterDataMapper.selectCount(w) > 0;
    }

    /**
     * 把 GeoServer 返回的元数据填充到 entity。
     */
    private void fillMetadata(RasterData entity, Map<String, Object> info,
                              String workspace, String storeName, String layerName) {
        entity.setWorkspace(workspace);
        entity.setCoverageStore(storeName);
        entity.setLayerName(layerName);
        entity.setWmsUrl(geoServerClient.buildWmsUrl(workspace));

        if (info.get("srs") != null) {
            entity.setCrs(info.get("srs").toString());
        }
        entity.setMinLon(toBigDecimal(info.get("minLon")));
        entity.setMinLat(toBigDecimal(info.get("minLat")));
        entity.setMaxLon(toBigDecimal(info.get("maxLon")));
        entity.setMaxLat(toBigDecimal(info.get("maxLat")));
        entity.setWidth(toInteger(info.get("width")));
        entity.setHeight(toInteger(info.get("height")));
    }

    private BigDecimal toBigDecimal(Object v) {
        if (v == null) return null;
        try {
            return new BigDecimal(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer toInteger(Object v) {
        if (v == null) return null;
        try {
            return Integer.valueOf(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Long getCurrentUserId() {
        try {
            return SecurityUtils.getCurrentUserId();
        } catch (Exception e) {
            // 无认证上下文时（如定时任务）返回 null
            return null;
        }
    }

    /**
     * 安全删除文件，失败仅记日志。
     */
    private void safeDeleteFile(String path) {
        try {
            fileUploadService.delete(path);
        } catch (Exception e) {
            log.warn("文件清理失败（可忽略）: {}", path, e);
        }
    }

    // ==========================================================
    // 查询
    // ==========================================================

    @Override
    public RasterDataResponseDTO getById(Long id) {
        RasterData entity = rasterDataMapper.selectById(id);
        if (entity == null || Boolean.TRUE.equals(entity.getIsDeleted())) {
            // 必须用静态工厂：new BusinessException(RC, "文案") 的第二参是 data，前端只会看到默认 message
            throw BusinessException.withMessageAndStatus(ResultCode.RASTER_NOT_FOUND,
                    "栅格数据不存在: " + id, HttpStatus.NOT_FOUND);
        }
        RasterDataResponseDTO dto = RasterConvert.toResponseDTO(entity);
        Region region = regionService.getRegionById(entity.getRegionId());
        if (region != null) {
            dto.setRegionName(region.getName());
        }
        return dto;
    }

    @Override
    public List<RasterDataResponseDTO> list(Long regionId, String dataType, String status) {
        LambdaQueryWrapper<RasterData> w = new LambdaQueryWrapper<>();
        w.eq(RasterData::getIsDeleted, false)
                .eq(regionId != null, RasterData::getRegionId, regionId)
                .eq(dataType != null && !dataType.isBlank(), RasterData::getDataType, dataType)
                .eq(status != null && !status.isBlank(), RasterData::getStatus, status)
                .orderByDesc(RasterData::getUploadTime);

        List<RasterData> list = rasterDataMapper.selectList(w);
        return list.stream().map(RasterConvert::toResponseDTO).toList();
    }

    // ==========================================================
    // 删除
    // ==========================================================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        RasterData entity = rasterDataMapper.selectById(id);
        if (entity == null || Boolean.TRUE.equals(entity.getIsDeleted())) {
            log.info("删除不存在的栅格，忽略: id={}", id);
            return;
        }

        // 1. 先软删 DB（事务内）
        rasterDataMapper.softDeleteById(id);

        // 2. 软删 layer_metadata
        layerMetadataService.deleteByLayerKey("polaris:raster_" + id);

        // 3. 事务提交后清理外部资源（GeoServer + 磁盘文件）
        final String workspace = entity.getWorkspace();
        final String storeName = entity.getCoverageStore();
        final String filePath = entity.getFilePath();

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        // 3.1 删除 GeoServer CoverageStore
                        if (workspace != null && storeName != null) {
                            try {
                                geoServerClient.deleteCoverageStore(workspace, storeName);
                            } catch (Exception e) {
                                log.warn("GeoServer 图层删除失败，需人工清理: {}/{}",
                                        workspace, storeName, e);
                            }
                        }
                        // 3.2 删除磁盘文件
                        if (filePath != null) {
                            safeDeleteFile(filePath);
                        }
                    }
                }
        );

        log.info("栅格数据已删除: id={}, name={}", id, entity.getName());
    }
}
