package com.example.java_weather_system.infrastructure.filehandler;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * 文件解析结果：所有文件类型统一的元数据契约。
 *
 * <p>公共字段固定（{@link #type} / {@link #bbox} / {@link #featureCount}），
 * 各类型专属字段放 {@link #extra}，避免为每种类型建子类。
 */
@Data
@Builder
public class FileMetadata {

    /** 文件类型标识：geojson / raster / csv */
    private String type;

    /** 几何类型：MultiPolygon / Point / ...（仅矢量文件） */
    private String geomType;

    /** 外接矩形 [minLon, minLat, maxLon, maxLat]（仅矢量文件，WGS84） */
    private double[] bbox;

    /** 要素数量（仅矢量文件） */
    private int featureCount;

    /** 扩展元数据：栅格宽高、CSV 列名等，可为 null */
    private Map<String, Object> extra;
    /** ★ 新增：规范化后的纯几何 GeoJSON（MultiPolygon 结构），用于 PostGIS 入库 */
    private String normalizedGeometry;
}
