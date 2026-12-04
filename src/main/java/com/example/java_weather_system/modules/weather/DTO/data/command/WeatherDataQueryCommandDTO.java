package com.example.java_weather_system.modules.weather.DTO.data.command;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
public class WeatherDataQueryCommandDTO {
    // ========== 查询条件 ==========
    @NotNull(message = "区域ID不能为空")
    private Long regionId;  // 区域ID（必填）

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startTime;  // 开始时间（可选）

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;    // 结束时间（可选）

    // ========== 分页参数 ==========
    @Min(value = 1, message = "页码最小为 1")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private Integer pageSize = 10;

    // ========== 排序参数 ==========
    private String sortField = "observedAt";  // 排序字段，默认按观测时间

    private String sortOrder = "DESC";        // 排序方向，默认降序
}
