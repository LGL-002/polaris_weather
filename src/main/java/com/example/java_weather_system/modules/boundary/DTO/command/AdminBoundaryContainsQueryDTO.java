package com.example.java_weather_system.modules.boundary.DTO.command;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 点所属区域查询参数。
 *
 * <p>典型用法：前端点击地图坐标，反查该点所属的所有行政边界。
 */
@Data
public class AdminBoundaryContainsQueryDTO {

    @NotNull(message = "经度不能为空")
    @DecimalMin(value = "-180", message = "经度不能小于 -180")
    @DecimalMax(value = "180",  message = "经度不能大于 180")
    private Double lon;

    @NotNull(message = "纬度不能为空")
    @DecimalMin(value = "-90", message = "纬度不能小于 -90")
    @DecimalMax(value = "90",  message = "纬度不能大于 90")
    private Double lat;

    /**
     * 可选：只查某个层级。
     * province / city / district，不传则返回所有级别。
     */
    private String level;
}
