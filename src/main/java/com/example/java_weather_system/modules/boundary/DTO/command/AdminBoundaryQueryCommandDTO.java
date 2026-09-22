package com.example.java_weather_system.modules.boundary.DTO.command;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class AdminBoundaryQueryCommandDTO {
    // ========== 分页参数 ==========
    @Min(value = 1, message = "页码最小为 1")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private Integer pageSize = 10;

    // ========== 查询参数 ==========
    /** 区域 ID，精确筛选 */
    private Long regionId;

    /** 行政层级：province / city / district，精确筛选 */
    private String level;

    /** 名称关键字，模糊匹配 */
    private String keyword;
}
