package com.example.java_weather_system.modules.boundary.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.java_weather_system.common.enums.UploadMode;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.infrastructure.filehandler.FileMetadata;
import com.example.java_weather_system.infrastructure.filehandler.FileUploadService;
import com.example.java_weather_system.infrastructure.storage.StoredFile;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryContainsQueryDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryQueryCommandDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundarySpatialQueryDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryUploadCommandDTO;
import com.example.java_weather_system.modules.boundary.DTO.response.*;
import com.example.java_weather_system.modules.boundary.convert.AdminBoundaryConvert;
import com.example.java_weather_system.modules.boundary.entity.AdminBoundary;
import com.example.java_weather_system.modules.boundary.enumClass.GeometryValidityReason;
import com.example.java_weather_system.modules.boundary.mapper.AdminBoundaryMapper;
import com.example.java_weather_system.modules.boundary.service.AdminBoundaryService;
import com.example.java_weather_system.modules.layer.service.LayerMetadataService;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.service.RegionService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AdminBoundaryServiceImpl implements AdminBoundaryService {

    @Resource
    private RegionService regionService;

    @Resource
    private FileUploadService fileUploadService;

    @Resource
    private AdminBoundaryMapper adminBoundaryMapper;

    @Resource
    private LayerMetadataService layerMetadataService;

    // 文件上传
    /** 边界业务允许的几何类型 */
    private static final Set<String> BOUNDARY_GEOM_TYPES = Set.of("Polygon", "MultiPolygon");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminBoundaryResponseDTO upload(MultipartFile file,
                                           AdminBoundaryUploadCommandDTO cmd) {
        // ==========================================================
        // 1. 校验区域
        // ==========================================================
        Region region = regionService.getRegionById(cmd.getRegionId());
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND,HttpStatus.NOT_FOUND);
        }
        String dirKey = (region.getCode() != null && !region.getCode().isBlank())
                ? region.getCode()
                : String.valueOf(region.getId());

        // ==========================================================
        // 2. 通用上传（校验 + 解析 + 存储）
        // ==========================================================
        FileUploadService.UploadResult result =
                fileUploadService.upload(file, "geojson/" + dirKey,"geojson");
        StoredFile storedFile = result.getStoredFile();
        FileMetadata metadata = result.getMetadata();
        String storedPath = storedFile.getPath();

        // 从这里开始文件已落盘，任何异常都要清理 storedPath
        try {
            // ======================================================
            // 3. 业务几何约束：边界只接受 Polygon / MultiPolygon
            // ======================================================
            if (!BOUNDARY_GEOM_TYPES.contains(metadata.getGeomType())) {
                throw BusinessException.withMessage(ResultCode.UNSUPPORTED_GEOMETRY_TYPE,
                        "行政边界必须是 Polygon 或 MultiPolygon，当前：" + metadata.getGeomType());
            }

            // ======================================================
            // 4. 查同区域现有边界
            // ======================================================
            AdminBoundary existing = findFirstByRegionId(cmd.getRegionId());

            // ======================================================
            // 5. 冲突处理
            // ======================================================
            if (existing != null) {
                // 5.1 内容完全相同 → 幂等返回
                if (storedFile.getHash().equals(existing.getFileHash())) {
                    log.info("边界内容未变化，幂等返回: regionId={}, existingId={}",
                            cmd.getRegionId(), existing.getId());
                    // 清理刚上传的重复文件（失败也无所谓，因为是重复内容）
                    safeDelete(storedPath);
                    return AdminBoundaryConvert.toResponseDTO(existing);
                }

                // 5.2 REJECT：拒绝
                if (cmd.getMode() == UploadMode.REJECT) {
                    throw BusinessException.withMessage(ResultCode.BOUNDARY_ALREADY_EXISTS,
                            "该区域已存在边界（id=" + existing.getId()
                                    + "），如需替换请设置 mode=REPLACE");
                }

                // 5.3 REPLACE：更新现有记录
                return doReplace(existing, storedPath, storedFile, metadata, cmd);
            }

            // ======================================================
            // 6. 新增（无冲突）
            // ======================================================
            return doInsert(storedPath, storedFile, metadata, cmd);

        } catch (Exception e) {
            // 兜底清理新文件（若已手动清理，deleteIfExists 会安全返回 false）
            safeDelete(storedPath);
            throw e;
        }
    }

    // ==========================================================
    // 内部方法
    // ==========================================================

    /**
     * 新增边界记录。
     */
    private AdminBoundaryResponseDTO doInsert(String storedPath, StoredFile storedFile,
                                              FileMetadata metadata,
                                              AdminBoundaryUploadCommandDTO cmd) {
        double[] bbox = metadata.getBbox();
        AdminBoundary entity = AdminBoundary.builder()
                .regionId(cmd.getRegionId())
                .name(cmd.getName())
                .level(cmd.getLevel())
                .geoJsonFilePath(storedPath)
                .fileHash(storedFile.getHash())
                .minLon(BigDecimal.valueOf(bbox[0]))
                .minLat(BigDecimal.valueOf(bbox[1]))
                .maxLon(BigDecimal.valueOf(bbox[2]))
                .maxLat(BigDecimal.valueOf(bbox[3]))
                .featureCount(metadata.getFeatureCount())
                .build();

        adminBoundaryMapper.insert(entity);
        adminBoundaryMapper.updateGeom(entity.getId(), metadata.getNormalizedGeometry());

        // 登记图层
        layerMetadataService.registerBoundaryLayer(entity);

        log.info("边界新增成功: id={}, regionId={}, name={}, features={}",
                entity.getId(), cmd.getRegionId(), cmd.getName(),
                metadata.getFeatureCount());

        return AdminBoundaryConvert.toResponseDTO(entity);
    }

    /**
     * 替换现有边界记录。
     *
     * <p>核心设计：
     * <ul>
     *     <li>保持原记录 id 不变（避免 layerKey 变化导致前端缓存失效）</li>
     *     <li>更新所有字段 + geom 列</li>
     *     <li>旧文件在事务提交后删除，避免回滚导致的数据丢失</li>
     * </ul>
     */
    private AdminBoundaryResponseDTO doReplace(AdminBoundary existing,
                                               String newStoredPath,
                                               StoredFile newStoredFile,
                                               FileMetadata metadata,
                                               AdminBoundaryUploadCommandDTO cmd) {
        String oldFilePath = existing.getGeoJsonFilePath();

        // 1. 更新实体字段（id 保持不变）
        double[] bbox = metadata.getBbox();
        existing.setName(cmd.getName());
        existing.setLevel(cmd.getLevel());
        existing.setGeoJsonFilePath(newStoredPath);
        existing.setFileHash(newStoredFile.getHash());
        existing.setMinLon(BigDecimal.valueOf(bbox[0]));
        existing.setMinLat(BigDecimal.valueOf(bbox[1]));
        existing.setMaxLon(BigDecimal.valueOf(bbox[2]));
        existing.setMaxLat(BigDecimal.valueOf(bbox[3]));
        existing.setFeatureCount(metadata.getFeatureCount());

        adminBoundaryMapper.updateById(existing);
        adminBoundaryMapper.updateGeom(existing.getId(), metadata.getNormalizedGeometry());

        // 2. 更新图层目录
        layerMetadataService.upsertBoundaryLayer(existing);

        // 3. 旧文件在事务提交后删除
        final String oldPath = oldFilePath;
        final Long entityId = existing.getId();
        if (StrUtil.isNotBlank(oldPath)) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            safeDeleteWithLog(oldPath, entityId);
                        }
                    }
            );
        }

        log.info("边界替换成功: id={}, regionId={}, name={}, 旧文件待删除={}",
                existing.getId(), cmd.getRegionId(), cmd.getName(), oldPath);

        return AdminBoundaryConvert.toResponseDTO(existing);
    }

    /**
     * 查同区域最新一条边界。
     */
    private AdminBoundary findFirstByRegionId(Long regionId) {
        LambdaQueryWrapper<AdminBoundary> w = new LambdaQueryWrapper<>();
        w.eq(AdminBoundary::getRegionId, regionId)
                .orderByDesc(AdminBoundary::getCreatedAt)
                .last("LIMIT 1");
        return adminBoundaryMapper.selectOne(w);
    }

    /**
     * 安全删除文件，失败静默忽略。
     */
    private void safeDelete(String path) {
        try {
            fileUploadService.delete(path);
        } catch (Exception e) {
            log.warn("文件清理失败（可忽略）: {}", path, e);
        }
    }

    /**
     * 事务提交后删除旧文件，失败仅记日志。
     */
    private void safeDeleteWithLog(String path, Long entityId) {
        try {
            boolean deleted = fileUploadService.delete(path);
            if (deleted) {
                log.info("旧文件已删除: entityId={}, path={}", entityId, path);
            } else {
                log.warn("旧文件不存在或已被删除: entityId={}, path={}", entityId, path);
            }
        } catch (Exception e) {
            log.warn("旧文件删除失败，需人工清理: entityId={}, path={}",
                    entityId, path, e);
        }
    }

    // 列出边界
    @Override
    public PageResponseDTO<AdminBoundaryResponseDTO> listBoundaries(AdminBoundaryQueryCommandDTO cmd) {
        // 1.分页对象
        Page<AdminBoundary> page = new Page<>(cmd.getPageNum(), cmd.getPageSize());
        // 2.动态条件：首参为 false 时整条条件不拼进 SQL
        LambdaQueryWrapper<AdminBoundary> qW = new LambdaQueryWrapper<>();
        qW.eq(cmd.getRegionId() != null , AdminBoundary::getRegionId, cmd.getRegionId())
                .eq(StrUtil.isNotBlank(cmd.getLevel()), AdminBoundary::getLevel, cmd.getLevel())
                .like(StrUtil.isNotBlank(cmd.getKeyword()), AdminBoundary::getName, cmd.getKeyword())
                .orderByDesc(AdminBoundary::getCreatedAt);
        // 3.执行分页（MyBatis-Plus 拦截器自动生成 LIMIT + COUNT）
        Page<AdminBoundary> result = adminBoundaryMapper.selectPage(page, qW);
        // 4.空列表直接返回，不抛异常
        if (result.getRecords().isEmpty() || result.getRecords() == null) {
            return new PageResponseDTO<>(
                    List.of(), result.getTotal(),
                    cmd.getPageNum(), cmd.getPageSize());
        }
        // 5. 批量补区域名，避免 N+1
        Set<Long> regionIds = result.getRecords().stream()
                .map(AdminBoundary::getRegionId)
                .collect(Collectors.toSet());
        // ★ 必须判空：listByIds 传空集合会生成 IN () 语法错误
        Map<Long, String> regionNameMap = regionIds.isEmpty()
                ? Map.of()
                : regionService.listByIds(regionIds).stream()
                .collect(Collectors.toMap(Region::getId, Region::getName));
        // 6. 实体 → DTO
        List<AdminBoundaryResponseDTO> list = result.getRecords().stream()
                .map(e -> {
                    AdminBoundaryResponseDTO dto = AdminBoundaryConvert.toResponseDTO(e);
                    dto.setRegionName(regionNameMap.get(e.getRegionId()));
                    return dto;
                })
                .toList();
        return new PageResponseDTO<>(
                list, result.getTotal(),
                cmd.getPageNum(), cmd.getPageSize());
    }

    // 查询边界详情，返回完整 GeoJSON 内容。
    @Override
    public AdminBoundaryDetailResponseDTO getBoundaryDetail(Long id) {
        // 1. 查实体
        AdminBoundary entity = adminBoundaryMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.BOUNDARY_NOT_FOUND,HttpStatus.NOT_FOUND);
        }

        // 2. 读文件（先 exists 再 load，区分"文件丢失"和"IO 异常"）
        String path = entity.getGeoJsonFilePath();
        if (!fileUploadService.exists(path)) {
            log.warn("边界文件丢失: id={}, path={}", id, path);
            throw new BusinessException(ResultCode.FILE_NOT_FOUND, HttpStatus.NOT_FOUND);
        }
        String geojson = new String(fileUploadService.load(path), StandardCharsets.UTF_8);

        // 3. 查区域名（详情只有一条，直接查就行，不做批量）
        Region region = regionService.getRegionById(entity.getRegionId());
        String regionName = region != null ? region.getName() : null;

        // 4. 组装
        return AdminBoundaryDetailResponseDTO.builder()
                .id(entity.getId())
                .regionId(entity.getRegionId())
                .regionName(regionName)
                .name(entity.getName())
                .level(entity.getLevel())
                .filePath(path)
                .bbox(AdminBoundaryConvert.toBbox(entity))
                .featureCount(entity.getFeatureCount())
                .geojson(geojson)
                .createdAt(entity.getCreatedAt())
                .build();
    }

    //删除边界数据
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBoundary(Long id) {
        // 1. 幂等处理
        AdminBoundary entity = adminBoundaryMapper.selectById(id);
        if (entity == null) {
            log.info("删除不存在的边界，忽略: id={}", id);
            return;
        }

        // 2. 先删 DB（事务内，失败自动回滚）
        adminBoundaryMapper.deleteById(id);
        log.info("边界记录已删除: id={}, name={}", id, entity.getName());

        //软删除图层元数据
        String layerKey = layerMetadataService.buildBoundaryLayerKey(id);
        layerMetadataService.deleteByLayerKey(layerKey);

        log.info("边界记录已删除: id={}, name={}", id, entity.getName());

        // 3. 文件删除必须等事务提交后执行：若事务回滚，文件还在，避免"库里有记录、磁盘文件已丢"
        final String filePathToDelete = entity.getGeoJsonFilePath();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    boolean deleted = fileUploadService.delete(filePathToDelete);
                    if (!deleted) {
                        log.warn("边界文件不存在或删除失败，需定时清理: {}", filePathToDelete);
                    }
                } catch (Exception e) {
                    // 清理失败只记日志，不能覆盖事务已成功的事实
                    log.warn("边界文件删除异常，需手动清理: {}", filePathToDelete, e);
                }
            }
        });
    }

    //下载边界数据
    @Override
    public AdminBoundaryDownloadDTO downloadBoundary(Long id) {
        // 1.查实体
        AdminBoundary entity = adminBoundaryMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.BOUNDARY_NOT_FOUND,HttpStatus.NOT_FOUND);
        }

        // 2.检查文件存在性（区分"记录没了"和"文件丢了"）
        String path = entity.getGeoJsonFilePath();
        if (!fileUploadService.exists(path)) {
            throw BusinessException.withMessageAndStatus(ResultCode.FILE_NOT_FOUND,
                    "边界文件已丢失，请联系管理员", HttpStatus.NOT_FOUND);
        }

        // 3. 读文件
        byte[] content = fileUploadService.load(path);
        // 4. 组装下载文件名
        //    命名规则：{边界名}_{区域ID}.geojson
        //    例："北京市行政边界_110000.geojson"
        String filename = buildDownloadFilename(entity);

        log.info("边界文件下载: id={}, name={}, size={}B",
                id, entity.getName(), content.length);

        return AdminBoundaryDownloadDTO.builder()
                .content(content)
                .filename(filename)
                .size(content.length)
                .build();
    }

    //空间框选查询
    @Override
    public PageResponseDTO<AdminBoundaryResponseDTO> searchByBbox(AdminBoundarySpatialQueryDTO cmd){
        // ---------- 1. 跨字段校验 ----------
        if (cmd.getMaxLat() <= cmd.getMinLat()) {
            throw BusinessException.withMessage(ResultCode.PARAM_ERROR,
                    "MinLat必须小于MaxLat");
        }
        if (cmd.getMaxLon() <= cmd.getMinLon()) {
            throw BusinessException.withMessage(ResultCode.PARAM_ERROR,
                    "MinLon必须小于MaxLon");
        }
        // ---------- 2. 分页 + 两级过滤 SQL ----------
        Page<AdminBoundary> page = new Page<>(cmd.getPageNum(), cmd.getPageSize());
        IPage<AdminBoundary> result = adminBoundaryMapper.searchByBbox(
                page,
                cmd.getMinLon(), cmd.getMinLat(),
                cmd.getMaxLon(), cmd.getMaxLat()
        );
        // ---------- 3. 空结果直接返回 ----------
        if (result.getRecords() == null || result.getRecords().isEmpty()) {
            return new PageResponseDTO<>(
                    List.of(), result.getTotal(),
                    cmd.getPageNum(), cmd.getPageSize());
        }
        // ---------- 4. 批量补区域名（避免 N+1） ----------
        Set<Long> regionIds = result.getRecords().stream()
                .map(AdminBoundary::getRegionId)
                .collect(Collectors.toSet());
        // ★ listByIds 空集合会生成 IN () 语法错，必须判空
        Map<Long, String> regionNameMap = regionIds.isEmpty()
                ? Map.of()
                : regionService.listByIds(regionIds).stream()
                .collect(Collectors.toMap(Region::getId, Region::getName));

        // ---------- 5. 实体 → DTO ----------
        List<AdminBoundaryResponseDTO> list = result.getRecords().stream()
                .map(e -> {
                    AdminBoundaryResponseDTO dto = AdminBoundaryConvert.toResponseDTO(e);
                    dto.setRegionName(regionNameMap.get(e.getRegionId()));
                    return dto;
                })
                .toList();

        return new PageResponseDTO<>(
                list, result.getTotal(),
                cmd.getPageNum(), cmd.getPageSize());
    }

    //点所属区域查询
    @Override
    public List<AdminBoundaryResponseDTO> findByPoint(AdminBoundaryContainsQueryDTO cmd) {
        log.info("点所属区域查询: lon={}, lat={}, level={}",
                cmd.getLon(), cmd.getLat(), cmd.getLevel());

        // 1. 空间查询
        List<AdminBoundary> list = adminBoundaryMapper.findByPoint(
                cmd.getLon(), cmd.getLat(), cmd.getLevel());

        // 2. 空结果直接返回（点落在无边界区域是正常情况，不抛异常）
        if (list.isEmpty()) {
            return List.of();
        }

        // 3. 批量补区域名（避免 N+1）
        Set<Long> regionIds = list.stream()
                .map(AdminBoundary::getRegionId)
                .collect(Collectors.toSet());

        Map<Long, String> regionNameMap = regionIds.isEmpty()
                ? Map.of()
                : regionService.listByIds(regionIds).stream()
                .collect(Collectors.toMap(Region::getId, Region::getName));

        // 4. 实体 → DTO
        return list.stream()
                .map(e -> {
                    AdminBoundaryResponseDTO dto = AdminBoundaryConvert.toResponseDTO(e);
                    dto.setRegionName(regionNameMap.get(e.getRegionId()));
                    return dto;
                })
                .toList();
    }

    //边界面积统计
    @Override
    public AdminBoundaryAreaResponseDTO calculateArea(Long id) {
        // 1. 查实体
        AdminBoundary entity = adminBoundaryMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.BOUNDARY_NOT_FOUND,HttpStatus.NOT_FOUND);
        }

        // 2. 一次 SQL 拿 面积 + 校验
        Map<String, Object> row = adminBoundaryMapper.calculateAreaWithValidity(id);
        if (row == null || row.get("aream2") == null) {
            log.warn("边界几何为空，无法计算面积: id={}", id);
            throw BusinessException.withMessageAndStatus(ResultCode.FILE_NOT_FOUND,
                    "边界几何数据缺失，请重新上传",HttpStatus.NOT_FOUND);
        }

        // 3. 拆解结果（注意 key 全小写）
        Double areaM2 = ((Number) row.get("aream2")).doubleValue();
        Boolean valid = (Boolean) row.get("valid");
        String reason = (String) row.get("reason");

        // 4. 枚举翻译中文
        GeometryValidityReason validity = GeometryValidityReason.fromReason(reason);

        if (!Boolean.TRUE.equals(valid)) {
            log.warn("边界几何无效，面积可能失真: id={}, reason={}", id, reason);
        }
        return AdminBoundaryAreaResponseDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .areaM2(areaM2)
                .geometryValid(valid)
                .validityMessage(Boolean.TRUE.equals(valid) ? null : validity.getMessage())
                .build();
    }

    @Override
    public AdminBoundaryValidityResponseDTO validateGeometry(Long id) {
        // 1. 查实体
        AdminBoundary entity = adminBoundaryMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.BOUNDARY_NOT_FOUND,HttpStatus.NOT_FOUND);
        }

        // 2. 校验
        Map<String, Object> result = adminBoundaryMapper.validateGeometry(id);
        if (result == null || result.get("valid") == null) {
            log.warn("边界几何为空，无法校验: id={}", id);
            throw BusinessException.withMessageAndStatus(ResultCode.FILE_NOT_FOUND,
                    "边界几何数据缺失，请重新上传",HttpStatus.NOT_FOUND);
        }

        Boolean valid = (Boolean) result.get("valid");
        String reason = (String) result.get("reason");
        String geomType = adminBoundaryMapper.getGeometryType(id);

        // 3. ★ 枚举替代 toFriendlyMessage
        GeometryValidityReason validity = GeometryValidityReason.fromReason(reason);

        // 4. 组装
        return AdminBoundaryValidityResponseDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .valid(valid)
                .reason(reason)
                .message(validity.getMessage())
                .geomType(geomType)
                .featureCount(entity.getFeatureCount())
                .bbox(AdminBoundaryConvert.toBbox(entity))
                .build();
    }

    //私有方法
    /**
     * 生成下载文件名。
     * 清洗掉文件名中不合法的字符（/ \ : * ? " < > |），避免响应头异常。
     */
    private String buildDownloadFilename(AdminBoundary entity) {
        String baseName = entity.getName();
        if (baseName == null || baseName.isBlank()) {
            baseName = "boundary_" + entity.getId();
        }
        // 去掉 Windows/Linux 文件名非法字符
        baseName = baseName.replaceAll("[\\\\/:*?\"<>|]", "_");
        return baseName + ".geojson";
    }


}