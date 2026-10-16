package com.example.java_weather_system.modules.station.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.java_weather_system.modules.station.entity.Station;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface StationMapper extends BaseMapper<Station> {

    /**
     * 插入采集点（含 PostGIS 点）。
     *
     * <p>{@code useGeneratedKeys} 让自增 id 回写到 entity。
     */
    @Insert("""
        INSERT INTO stations (
            name, station_code, region_id, provider,
            qweather_location_id, metadata, is_active,
            location, created_at, updated_at
        ) VALUES (
            #{name}, #{stationCode}, #{regionId}, #{provider},
            #{qweatherLocationId},
            #{metadata, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler}::jsonb,
            #{isActive},
            ST_SetSRID(ST_Point(#{longitude}, #{latitude}), 4326),
            CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
        )
    """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertWithLocation(Station station);

    /**
     * 按 id 查询（含经纬度拆解）。
     */
    @Select("""
        SELECT
            id, name, station_code, region_id, provider,
            qweather_location_id, metadata, is_active, is_deleted,
            created_at, updated_at,
            ST_X(location) AS longitude,
            ST_Y(location) AS latitude
        FROM stations
        WHERE id = #{id} AND is_deleted = false
    """)
    Station selectByIdWithLocation(@Param("id") Long id);

    /**
     * 列表查询（含过滤条件）。
     *
     * <p>动态条件用 {@code <script>} 标签，避免拼 SQL。
     */
    @Select("""
        <script>
        SELECT
            id, name, station_code, region_id, provider,
            qweather_location_id, metadata, is_active, is_deleted,
            created_at, updated_at,
            ST_X(location) AS longitude,
            ST_Y(location) AS latitude
        FROM stations
        WHERE is_deleted = false
        <if test="regionId != null">
            AND region_id = #{regionId}
        </if>
        <if test="isActive != null">
            AND is_active = #{isActive}
        </if>
        <if test="keyword != null and keyword != ''">
            AND name ILIKE '%' || #{keyword} || '%'
        </if>
        ORDER BY created_at DESC
        </script>
    """)
    List<Station> listWithLocation(@Param("regionId") Long regionId,
                                   @Param("isActive") Boolean isActive,
                                   @Param("keyword") String keyword);

    /**
     * 更新采集点（不更新 location，如需改位置用 {@link #updateLocation}）。
     */
    @Update("""
        UPDATE stations
        SET name = #{name},
            station_code = #{stationCode},
            region_id = #{regionId},
            provider = #{provider},
            qweather_location_id = #{qweatherLocationId},
            metadata = #{metadata, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler}::jsonb,
            is_active = #{isActive},
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id} AND is_deleted = false
    """)
    int updateStation(Station station);

    /**
     * 更新位置。
     */
    @Update("""
        UPDATE stations
        SET location = ST_SetSRID(ST_Point(#{longitude}, #{latitude}), 4326),
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id} AND is_deleted = false
    """)
    int updateLocation(@Param("id") Long id,
                       @Param("longitude") Double longitude,
                       @Param("latitude") Double latitude);

    /**
     * 软删除。
     */
    @Update("""
        UPDATE stations
        SET is_deleted = true,
            deleted_at = CURRENT_TIMESTAMP
        WHERE id = #{id} AND is_deleted = false
    """)
    int softDeleteById(@Param("id") Long id);

    /**
     * 检查 station_code 是否已存在（排除自身）。
     */
    @Select("""
        <script>
        SELECT COUNT(*) FROM stations
        WHERE station_code = #{code}
          AND is_deleted = false
        <if test="excludeId != null">
            AND id != #{excludeId}
        </if>
        </script>
    """)
    int countByStationCode(@Param("code") String code,
                           @Param("excludeId") Long excludeId);

    /**
     * 导出所有启用的采集点为 GeoJSON FeatureCollection。
     *
     * <p>一条 SQL 生成完整的 GeoJSON，Java 侧直接返回字符串。
     */
    @Select("""
        SELECT jsonb_build_object(
            'type', 'FeatureCollection',
            'features', COALESCE(jsonb_agg(
                jsonb_build_object(
                    'type', 'Feature',
                    'geometry', ST_AsGeoJSON(location)::jsonb,
                    'properties', jsonb_build_object(
                        'id', id,
                        'name', name,
                        'stationCode', station_code,
                        'regionId', region_id,
                        'provider', provider,
                        'isActive', is_active
                    )
                )
            ), '[]'::jsonb)
        )::text
        FROM stations
        WHERE is_deleted = false AND is_active = true AND location IS NOT NULL
    """)
    String exportAsGeoJson();
}