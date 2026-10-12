package com.example.java_weather_system.common.enums;

/**
 * 图层类型。
 *
 * <p>决定前端用什么方式渲染：
 * <ul>
 *     <li>{@link #VECTOR} → 用 GeoJSON 渲染矢量</li>
 *     <li>{@link #RASTER} → 用 WMS 加载栅格图像</li>
 *     <li>{@link #TILE}   → 用 XYZ 加载瓦片</li>
 * </ul>
 */
public enum LayerType {
    VECTOR,
    RASTER,
    TILE
}
