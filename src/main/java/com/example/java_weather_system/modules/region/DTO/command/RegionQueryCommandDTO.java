package com.example.java_weather_system.modules.region.DTO.command;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class RegionQueryCommandDTO {
    // ========== 分页参数 ==========
    @Min(value = 1, message = "页码最小为 1")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private Integer pageSize = 10;

    // ========== 筛选参数（可选） ==========
    private String keyword;          // 模糊搜索：地区名

    private String landType;         // 筛选：用地类型

    private String sortField;        // 排序字段：createdAt / id

    private String sortOrder;        // 排序方向：ASC / DESC
}
