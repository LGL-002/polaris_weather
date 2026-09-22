package com.example.java_weather_system.modules.user.DTO.command;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class UserQueryCommandDTO {
    // ========== 分页参数 ==========
    @Min(value = 1, message = "页码最小为 1")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private Integer pageSize = 10;

    // ========== 筛选参数（可选） ==========
    private String keyword;          // 模糊搜索：用户名/手机/邮箱

    private String status;           // 状态：ACTIVE / LOCKED / DELETED

    private String role;             // 角色：admin / user

    private String sortField;        // 排序字段：createdAt / lastLogin / id

    private String sortOrder;        // 排序方向：ASC / DESC
}
