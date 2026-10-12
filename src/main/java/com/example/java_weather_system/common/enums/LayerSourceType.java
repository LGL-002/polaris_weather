package com.example.java_weather_system.common.enums;

/**
 * 图层数据源类型。
 */
public enum LayerSourceType {

    /** 业务矢量数据，直连 PostGIS，前端拉 GeoJSON */
    POSTGIS,

    /** GeoServer 发布，前端用 WMS */
    GEOSERVER,

    /** 天地图官方服务 */
    TIANDITU,

    /** 标准 XYZ 瓦片服务 */
    XYZ
}
