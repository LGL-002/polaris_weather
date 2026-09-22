package com.example.java_weather_system.modules.boundary.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.java_weather_system.modules.boundary.entity.AdminBoundary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AdminBoundaryMapper extends BaseMapper<AdminBoundary> {
    /**
     * 用 GeoJSON 字符串更新 PostGIS geom 列。
     * ST_Multi 保证类型与表定义的 MultiPolygon 一致。
     */
    @Update("""
        UPDATE admin_boundaries
        SET geom = ST_Multi(ST_GeomFromGeoJSON(#{geojson}))
        WHERE id = #{id}
    """)
    int updateGeom(@Param("id") Long id, @Param("geojson") String geojson);
}
