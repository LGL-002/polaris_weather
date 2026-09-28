package com.example.java_weather_system.modules.boundary.DTO.command;

import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * 空间框选查询参数。
 *
 * <p>用户画一个矩形，查询所有与矩形相交的边界。
 */
@Data
public class AdminBoundarySpatialQueryDTO {

    @NotNull(message = "minLon 不能为空")
    @DecimalMin(value = "-180", message = "minLon 不能小于 -180")
    @DecimalMax(value = "180",  message = "minLon 不能大于 180")
    private Double minLon;

    @NotNull(message = "minLat 不能为空")
    @DecimalMin(value = "-90", message = "minLat 不能小于 -90")
    @DecimalMax(value = "90",  message = "minLat 不能大于 90")
    private Double minLat;

    @NotNull(message = "maxLon 不能为空")
    @DecimalMin(value = "-180", message = "maxLon 不能小于 -180")
    @DecimalMax(value = "180",  message = "maxLon 不能大于 180")
    private Double maxLon;

    @NotNull(message = "maxLat 不能为空")
    @DecimalMin(value = "-90", message = "maxLat 不能小于 -90")
    @DecimalMax(value = "90",  message = "maxLat 不能大于 90")
    private Double maxLat;

    @Min(value = 1,   message = "页码不能小于 1")
    private Integer pageNum = 1;

    @Min(value = 1,   message = "每页数量不能小于 1")
    @Max(value = 200, message = "每页数量不能超过 200")
    private Integer pageSize = 20;
}
