package com.example.java_weather_system.modules.boundary.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.java_weather_system.modules.boundary.entity.AdminBoundary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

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


    /**
     * 空间框选：查询与给定矩形相交的所有边界。
     *
     * <p>两级过滤策略：
     * <ol>
     *     <li><b>B-tree 粗筛</b>：用 min_lon/max_lon/min_lat/max_lat 四列判断
     *         "两个矩形是否有重叠"，走 {@code idx_admin_boundaries_bbox} 索引。
     *         过滤掉 bbox 完全不相交的数据（占大多数）。</li>
     *     <li><b>GIST 细筛</b>：用 {@code ST_Intersects} 做真正的几何相交判断，
     *         走 {@code idx_admin_boundaries_geom} 索引。
     *         过滤掉"bbox 相交但几何不相交"的假阳性。</li>
     * </ol>
     *
     * <p>矩形重叠判断公式（不会写错的关键）：
     * <pre>
     *   两个矩形 A、B 相交 ⟺
     *     A.minX &lt;= B.maxX  AND  A.maxX &gt;= B.minX  AND
     *     A.minY &lt;= B.maxY  AND  A.maxY &gt;= B.minY
     * </pre>
     * 记忆法："我的左边 &lt;= 你的右边，我的右边 &gt;= 你的左边"。
     * 这里 A = 数据库中的边界 bbox，B = 查询框 bbox。
     */
    @Select("""
        SELECT *
        FROM admin_boundaries
        WHERE min_lon <= #{maxLon} AND max_lon >= #{minLon}
          AND min_lat <= #{maxLat} AND max_lat >= #{minLat}
          AND ST_Intersects(geom, ST_MakeEnvelope(#{minLon}, #{minLat}, #{maxLon}, #{maxLat}, 4326))
        ORDER BY created_at DESC
    """)
    IPage<AdminBoundary> searchByBbox(Page<AdminBoundary> page,
                                      @Param("minLon") double minLon,
                                      @Param("minLat") double minLat,
                                      @Param("maxLon") double maxLon,
                                      @Param("maxLat") double maxLat);

    /**
     * 点所属区域查询：返回所有包含该点的边界。
     *
     * <p>为什么用 {@code ST_Intersects} 而不是 {@code ST_Contains}？
     * 见类注释：边界线上的点用 ST_Contains 会漏，ST_Intersects 语义更宽容。
     *
     * <p>SQL 走 {@code idx_admin_boundaries_geom} GIST 索引：
     * PostGIS 先做 bbox 相交判断（索引层），再做精确的几何判断（过滤层），
     * 等价于我们自己写的两级过滤，但由 PostGIS 内部完成。
     *
     * <p>排序：省 → 市 → 区，方便前端按层级展示。
     */
    @Select("""
        <script>
        SELECT * FROM admin_boundaries
        WHERE ST_Intersects(geom, ST_SetSRID(ST_Point(#{lon}, #{lat}), 4326))
        <if test="level != null and level != ''">
            AND level = #{level}
        </if>
        ORDER BY
            CASE level
                WHEN 'province' THEN 1
                WHEN 'city'     THEN 2
                WHEN 'district' THEN 3
                ELSE 4
            END,
            created_at DESC
        </script>
    """)
    List<AdminBoundary> findByPoint(@Param("lon") double lon,
                                    @Param("lat") double lat,
                                    @Param("level") String level);

    /**
     * 计算边界面积（平方米）。
     *
     * <p>关键：{@code geom::geography} 转换，让 ST_Area 返回平方米而不是平方度。
     *
     * <p>geom 为 NULL 时返回 NULL，Service 层需判空。
     */
    @Select("""
        SELECT ST_Area(geom::geography)
        FROM admin_boundaries
        WHERE id = #{id}
    """)
    Double calculateArea(@Param("id") Long id);

    /**
     * 获取几何类型（用于校验结果展示）。
     * 返回如 "ST_MultiPolygon"，NULL 时返回 NULL。
     */
    @Select("""
        SELECT ST_GeometryType(geom)
        FROM admin_boundaries
        WHERE id = #{id}
    """)
    String getGeometryType(@Param("id") Long id);

    /**
     * 校验几何有效性。
     *
     * <p>返回 Map 包含两个 key：
     * <ul>
     *     <li>{@code valid}：Boolean</li>
     *     <li>{@code reason}：String，如 "Valid Geometry" 或 "Self-intersection[...]"</li>
     * </ul>
     *
     * <p>一次查询拿两个值，避免两次 DB 往返。
     */
    @Select("""
        SELECT
            ST_IsValid(geom)              AS valid,
            ST_IsValidReason(geom)        AS reason
        FROM admin_boundaries
        WHERE id = #{id}
    """)
    Map<String, Object> validateGeometry(@Param("id") Long id);

    /**
     * 一次查询同时拿：面积 + 有效性 + 原因 + 几何类型。
     * <p>返回的 Map key：
     * <ul>
     *     <li>{@code aream2}    Double 面积（平方米）</li>
     *     <li>{@code valid}     Boolean 是否有效</li>
     *     <li>{@code reason}    String  ST_IsValidReason 原始输出</li>
     *     <li>{@code geomtype}  String  ST_GeometryType</li>
     * </ul>
     *
     * <p>⚠️ PostgreSQL 会把列名转小写，所以 key 用全小写。
     */
    @Select("""
    SELECT
        ST_Area(geom::geography) AS areaM2,
        ST_IsValid(geom)         AS valid,
        ST_IsValidReason(geom)   AS reason,
        ST_GeometryType(geom)    AS geomType
    FROM admin_boundaries
    WHERE id = #{id}
""")
    Map<String, Object> calculateAreaWithValidity(@Param("id") Long id);
}
