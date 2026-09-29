package com.example.java_weather_system.modules.boundary.service;

import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryContainsQueryDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryQueryCommandDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundarySpatialQueryDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryUploadCommandDTO;
import com.example.java_weather_system.modules.boundary.DTO.response.AdminBoundaryDetailResponseDTO;
import com.example.java_weather_system.modules.boundary.DTO.response.AdminBoundaryDownloadDTO;
import com.example.java_weather_system.modules.boundary.DTO.response.AdminBoundaryResponseDTO;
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

    PageResponseDTO<AdminBoundaryResponseDTO> searchByBbox(AdminBoundarySpatialQueryDTO cmd);

    List<AdminBoundaryResponseDTO> findByPoint(AdminBoundaryContainsQueryDTO cmd);
}
