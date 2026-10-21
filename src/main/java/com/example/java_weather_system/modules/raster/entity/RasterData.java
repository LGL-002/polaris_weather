package com.example.java_weather_system.modules.raster.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 栅格数据实体。
 *
 * <p><b>数据生命周期</b>：
 * <pre>
 *   PENDING ──▶ PROCESSING ──▶ PUBLISHED
 *                    │
 *                    └──▶ FAILED（error_message 记录原因）
 * </pre>
 *
 * <p><b>与 {@code layer_metadata} 的关系</b>：
 * 只有 {@code status=PUBLISHED} 的记录才登记到 {@code layer_metadata}，
 * 前端才能通过 {@code GET /layers} 看到。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("raster_data")
public class RasterData {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联的区域ID */
    private Long regionId;

    /** 栅格类型：dem / temperature_grid / precipitation_grid */
    private String dataType;

    /** 本地磁盘存储路径 */
    private String filePath;

    /** 展示名称 */
    private String name;

    /** 空间分辨率（米），最简版暂不填 */
    private BigDecimal resolution;

    /** 文件 MD5（幂等判断） */
    private String fileHash;

    /** 上传者用户ID */
    private Long uploadedBy;

    /** 上传时间 */
    private OffsetDateTime uploadTime;

    // ==================== GeoServer 关联 ====================
    /** GeoServer workspace */
    private String workspace;

    /** GeoServer CoverageStore 名称 */
    private String coverageStore;

    /** GeoServer 图层名（不含 workspace 前缀） */
    private String layerName;

    /** WMS 服务地址（不含参数） */
    private String wmsUrl;

    // ==================== 栅格元数据 ====================
    private Integer width;
    private Integer height;
    private Integer bandCount;
    private String crs;
    private BigDecimal minLon;
    private BigDecimal minLat;
    private BigDecimal maxLon;
    private BigDecimal maxLat;

    // ==================== 状态机 ====================
    /** PENDING / PROCESSING / PUBLISHED / FAILED */
    private String status;

    /** 失败原因 */
    private String errorMessage;

    // ==================== 审计 ====================
    private Boolean isDeleted;
    private OffsetDateTime deletedAt;
    private OffsetDateTime updatedAt;
}
