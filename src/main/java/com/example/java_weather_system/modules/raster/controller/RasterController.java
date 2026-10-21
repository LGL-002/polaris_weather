package com.example.java_weather_system.modules.raster.controller;

import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.raster.DTO.command.RasterUploadCommandDTO;
import com.example.java_weather_system.modules.raster.DTO.response.RasterDataResponseDTO;
import com.example.java_weather_system.modules.raster.DTO.response.RasterUploadResponseDTO;
import com.example.java_weather_system.modules.raster.service.RasterUploadService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 栅格数据接口。
 */
@RestController
@RequestMapping("/raster")
public class RasterController {

    @Resource
    private RasterUploadService rasterUploadService;

    /**
     * 上传栅格数据（GeoTIFF）。
     *
     * <p><b>注意</b>：这是耗时操作。GeoServer 发布大文件可能几十秒。
     * 前端要提示用户"处理中"。未来会改成异步任务。
     *
     * <pre>
     * POST /raster/upload
     * Content-Type: multipart/form-data
     *
     * file:     GeoTIFF 文件
     * regionId: 区域 ID
     * name:     数据名称
     * dataType: dem / temperature_grid / precipitation_grid
     * </pre>
     */
    @PostMapping("/upload")
    @PreAuthorize("hasRole('admin')")
    public Result<RasterUploadResponseDTO> upload(
            @RequestParam("file") MultipartFile file,
            @Valid @ModelAttribute RasterUploadCommandDTO cmd) {
        return Result.success(rasterUploadService.upload(file, cmd));
    }

    /**
     * 查询栅格详情。
     */
    @GetMapping("/{id:\\d+}")
    public Result<RasterDataResponseDTO> getById(@PathVariable("id") Long id) {
        return Result.success(rasterUploadService.getById(id));
    }

    /**
     * 列表查询。
     */
    @GetMapping
    public Result<List<RasterDataResponseDTO>> list(
            @RequestParam(required = false) Long regionId,
            @RequestParam(required = false) String dataType,
            @RequestParam(required = false) String status) {
        return Result.success(rasterUploadService.list(regionId, dataType, status));
    }

    /**
     * 删除栅格（DB + GeoServer + 磁盘）。
     */
    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> delete(@PathVariable("id") Long id) {
        rasterUploadService.delete(id);
        return Result.success();
    }
}
