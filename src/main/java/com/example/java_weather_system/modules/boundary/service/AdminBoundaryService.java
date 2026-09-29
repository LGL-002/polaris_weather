package com.example.java_weather_system.modules.boundary.service;

import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryContainsQueryDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryQueryCommandDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundarySpatialQueryDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryUploadCommandDTO;
import com.example.java_weather_system.modules.boundary.DTO.response.*;
import com.example.java_weather_system.modules.boundary.mapper.AdminBoundaryMapper;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AdminBoundaryService {
    /**
     * 上传行政边界数据。
     *
     * @throws com.example.java_weather_system.common.exception.BusinessException
     *         文件格式错误（FILE_FORMAT_ERROR）或文件内容错误（FILE_CONTENT_ERROR）
     */
    AdminBoundaryResponseDTO upload(MultipartFile file, AdminBoundaryUploadCommandDTO cmd);

    /**
     * 分页查询行政边界元数据列表。
     *
     * <p>只返回元数据（bbox / featureCount / 区域名等），
     * 不返回 GeoJSON 内容。详情请调 {@link #getBoundaryDetail(Long)}。
     */
    PageResponseDTO<AdminBoundaryResponseDTO> listBoundaries(AdminBoundaryQueryCommandDTO cmd);

    /**
     * 查询行政边界详情，包含完整 GeoJSON 内容供前端渲染。
     *
     * @throws com.example.java_weather_system.common.exception.BusinessException
     *         边界不存在（BOUNDARY_NOT_FOUND）或文件丢失（FILE_NOT_FOUND）
     */
    AdminBoundaryDetailResponseDTO getBoundaryDetail(Long id);

    /**
     * 硬删除行政边界：同时删除 DB 记录和磁盘文件。
     *
     * <p>幂等：删除不存在的资源视为成功，不做错误提示。
     * <p>顺序：先删 DB（事务内），后删文件（事务外，失败仅记日志）。
     */
    void deleteBoundary(Long id);

    /**
     * 下载边界的原始 GeoJSON 文件。
     *
     * <p>数据源：读磁盘原始文件，保留 feature properties。
     *
     * <p>与 {@link #getBoundaryDetail(Long)} 的区别：
     * <ul>
     *     <li>detail 返回 JSON 包装，供前端渲染地图</li>
     *     <li>download 返回原始文件流，供用户下载/存档</li>
     * </ul>
     */
    AdminBoundaryDownloadDTO downloadBoundary(Long id);

    /**
     * 空间框选查询：返回所有与指定矩形相交的边界。
     *
     * <p>两级过滤：bbox 四列 B-tree 粗筛 + ST_Intersects GIST 细筛。
     * 详见 {@link AdminBoundaryMapper#searchByBbox}。
     *
     * <p>校验规则：
     * <ul>
     *     <li>minLon &lt; maxLon（DTO 注解管不了跨字段）</li>
     *     <li>minLat &lt; maxLat</li>
     *     <li>查询框面积 &gt; 0（防止退化成一个点）</li>
     * </ul>
     */
    PageResponseDTO<AdminBoundaryResponseDTO> searchByBbox(AdminBoundarySpatialQueryDTO cmd);

    /**
     * 点所属区域查询：返回所有包含该点的行政边界。
     *
     * <p>与列表查询的区别：
     * <ul>
     *     <li>列表查询走 B-tree + 分页</li>
     *     <li>点查询走 GIST 空间索引，不分页（点所属的层级数量有限，一般 ≤ 5 条）</li>
     * </ul>
     *
     * <p>返回结果按 省 → 市 → 区 排序，方便前端按层级展示。
     */
    List<AdminBoundaryResponseDTO> findByPoint(AdminBoundaryContainsQueryDTO cmd);

    /**
     * 计算边界面积，返回单位结果。
     */
    public AdminBoundaryAreaResponseDTO calculateArea(Long id);

    /**
     * 校验边界几何是否有效。
     *
     * <p>为什么需要校验？GeoJSON 规范允许"自相交多边形"等无效几何，
     * 会导致面积计算错误、空间判断异常、GeoServer 发布失败。
     *
     * <p>PostGIS 提供 {@code ST_MakeValid} 可自动修复，但修复结果可能不符合预期，
     * 所以本接口只诊断不修复，让用户用 QGIS 手动处理。
     */
    public AdminBoundaryValidityResponseDTO validateGeometry(Long id);
}
