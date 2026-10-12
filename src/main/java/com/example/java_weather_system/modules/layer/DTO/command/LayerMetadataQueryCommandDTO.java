package com.example.java_weather_system.modules.layer.DTO.command;

import lombok.Data;

/**
 * 图层查询参数。
 */
@Data
public class LayerMetadataQueryCommandDTO {

    /** 分类过滤：base / boundary / weather / imagery，空则查全部 */
    private String category;

    /** 只返回默认显示的图层，默认 false（返回全部） */
    private Boolean onlyVisible = false;
}
