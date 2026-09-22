package com.example.java_weather_system.modules.region.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 区域表实体类
 */
@Data
@Builder
@TableName("regions")
public class Region {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String code;

    //区域类型：administrative（行政区域）、monitor_point（监测点）
    @TableField("region_type")
    private String regionType;

    //纬度（精度6位小数）
    private BigDecimal latitude;

    //经度（精度6位小数）
    private BigDecimal longitude;

    //海拔（精度2位小数）
    private BigDecimal elevation;

    //土地类型
    @TableField("land_type")
    private String landType;

    //创建者ID（外键关联 users.id）
    @TableField("creator_id")
    private Long creatorId;

    //创建时间，自动填充
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;

    //软删除
    @TableField("is_deleted")
    private boolean Deleted;
    //删除时间
    @TableField("deleted_at")
    private OffsetDateTime deletedAt;
}