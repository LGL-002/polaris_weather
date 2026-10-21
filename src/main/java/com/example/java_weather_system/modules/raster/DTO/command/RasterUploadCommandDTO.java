package com.example.java_weather_system.modules.raster.DTO.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 栅格上传参数。
 */
@Data
public class RasterUploadCommandDTO {

    @NotNull(message = "区域ID不能为空")
    private Long regionId;

    @NotBlank(message = "名称不能为空")
    private String name;

    /**
     * 栅格类型。
     * <p>取值：{@code dem} / {@code temperature_grid} / {@code precipitation_grid}。
     * <p>受 DB CHECK 约束限制，值域由 {@code chk_raster_data_type} 保证。
     */
    @NotBlank(message = "栅格类型不能为空")
    private String dataType;
}
