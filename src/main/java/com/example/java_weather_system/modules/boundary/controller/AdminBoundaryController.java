package com.example.java_weather_system.modules.boundary.controller;

import com.example.java_weather_system.common.response.PageResponseDTO;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryContainsQueryDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryQueryCommandDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundarySpatialQueryDTO;
import com.example.java_weather_system.modules.boundary.DTO.command.AdminBoundaryUploadCommandDTO;
import com.example.java_weather_system.modules.boundary.DTO.response.*;
import com.example.java_weather_system.modules.boundary.service.AdminBoundaryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/admin-boundary")
@RequiredArgsConstructor
public class AdminBoundaryController {

    private final AdminBoundaryService adminBoundaryService;
    //上传边界数据
    @PostMapping("/upload")
    @PreAuthorize("hasRole('admin')")
    public Result<AdminBoundaryResponseDTO> uploadBoundaries(
            @Valid @ModelAttribute AdminBoundaryUploadCommandDTO commandDTO,
            @RequestParam("file") MultipartFile file
    ) {
        return Result.success(adminBoundaryService.upload(file,commandDTO));
    }

    /**
     * 分页查询边界列表（元数据）。
     *
     * <p>登录用户均可访问（查询类接口不做管理员限制）。
     */
    @GetMapping
    public Result<PageResponseDTO<AdminBoundaryResponseDTO>> listBoundaries(
            @Valid @ModelAttribute AdminBoundaryQueryCommandDTO cmd) {
        return Result.success(adminBoundaryService.listBoundaries(cmd));
    }

    /**
     * 查询边界详情（含完整 GeoJSON，供前端地图渲染）。
     */
    @GetMapping("/{id:\\d+}")
    public Result<AdminBoundaryDetailResponseDTO> getBoundaryDetail(
            @PathVariable("id") Long id) {
        return Result.success(adminBoundaryService.getBoundaryDetail(id));
    }

    /**
     * 硬删除边界（同时删除 DB 记录和磁盘文件）。
     * 仅管理员可调用。
     */
    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> deleteBoundary(@PathVariable("id") Long id) {
        adminBoundaryService.deleteBoundary(id);
        return Result.success();
    }

    /**
     * 下载原始 GeoJSON 文件。
     * <p>响应头设计:
     * <ul>
     *     <li>{@code Content-Type: application/geo+json}（RFC 7946 标准）</li>
     *     <li>{@code Content-Disposition: attachment; filename*=UTF-8''...} 兼容中文</li>
     *     <li>{@code Content-Length} 让浏览器显示下载进度</li>
     * </ul>
     */
    @GetMapping("/{id:\\d+}/download")
    public ResponseEntity<Resource> downloadBoundary(@PathVariable("id") Long id) {
        AdminBoundaryDownloadDTO dto = adminBoundaryService.downloadBoundary(id);

        // RFC 5987 编码文件名，兼容中文、空格、特殊字符
        // + 号会被解码成空格，所以手动替换回 %20
        String encodedFilename = URLEncoder
                .encode(dto.getFilename(), StandardCharsets.UTF_8)
                .replace("+", "%20");

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "application/geo+json")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + encodedFilename + "\"; " +
                                "filename*=UTF-8''" + encodedFilename)
                .contentLength(dto.getSize())
                .body(new ByteArrayResource(dto.getContent()));
    }

    /**
     * 空间框选查询。
     *
     * <p>典型用法：前端地图拖动/缩放时，把当前视口的 bbox 传给后端，
     * 返回该范围内的边界用于渲染。
     *
     * <pre>
     * GET /admin-boundary/search?minLon=115.7&minLat=39.4&maxLon=117.4&maxLat=41.1
     * </pre>
     */
    @GetMapping("/search")
    public Result<PageResponseDTO<AdminBoundaryResponseDTO>> searchByBbox(
            @Valid @ModelAttribute AdminBoundarySpatialQueryDTO cmd) {
        return Result.success(adminBoundaryService.searchByBbox(cmd));
    }

    /**
     * 点所属区域查询。
     *
     * <p>典型场景：前端点击地图，反查该点属于哪些行政边界。
     *
     * <pre>
     * GET /admin-boundary/contains?lon=116.4&lat=39.9
     * GET /admin-boundary/contains?lon=116.4&lat=39.9&level=city
     * </pre>
     *
     * <p>返回结果按 省 → 市 → 区 排序，前端按顺序展示即可。
     */
    @GetMapping("/contains")
    public Result<List<AdminBoundaryResponseDTO>> findByPoint(
            @Valid @ModelAttribute AdminBoundaryContainsQueryDTO cmd) {
        return Result.success(adminBoundaryService.findByPoint(cmd));
    }

    /**
     * 计算边界面积。
     *
     * <pre>
     * GET /admin-boundary/1/area
     * </pre>
     *
     * <p>返回多单位面积（平方米、平方公里、公顷、亩）。
     */
    @GetMapping("/{id:\\d+}/area")
    public Result<AdminBoundaryAreaResponseDTO> calculateArea(@PathVariable("id") Long id) {
        return Result.success(adminBoundaryService.calculateArea(id));
    }

    /**
     * 校验边界几何有效性。
     *
     * <pre>
     * GET /admin-boundary/1/validate
     * </pre>
     *
     * <p>返回有效性和原因，供管理员排查上传的 GeoJSON 是否有几何问题。
     */
    @GetMapping("/{id:\\d+}/validate")
    public Result<AdminBoundaryValidityResponseDTO> validateGeometry(@PathVariable("id") Long id) {
        return Result.success(adminBoundaryService.validateGeometry(id));
    }
}
