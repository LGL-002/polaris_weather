package com.example.java_weather_system.modules.raster.service;

import com.example.java_weather_system.modules.raster.DTO.command.RasterUploadCommandDTO;
import com.example.java_weather_system.modules.raster.DTO.response.RasterDataResponseDTO;
import com.example.java_weather_system.modules.raster.DTO.response.RasterUploadResponseDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface RasterUploadService {

    /** 上传并发布栅格数据。 */
    RasterUploadResponseDTO upload(MultipartFile file, RasterUploadCommandDTO cmd);

    /** 查询详情。 */
    RasterDataResponseDTO getById(Long id);

    /** 列表查询。 */
    List<RasterDataResponseDTO> list(Long regionId, String dataType, String status);

    /** 删除（DB + GeoServer + 磁盘）。 */
    void delete(Long id);
}
