package com.example.java_weather_system.modules.boundary.DTO.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminBoundaryAreaResponseDTO {
    private Long id;
    private String name;

    /**
     * 面积（平方米，球面模型计算，误差 <1%）。
     * 单位固定，前端按需转换展示。
     */
    private Double areaM2;
    /**
     * 几何是否有效。
     * true = 面积可信；false = 面积可能失真，请看 validityMessage。
     */
    private Boolean geometryValid;

    /**
     * 几何无效时的中文提示；有效时为 null。
     * 复用 GeometryValidityReason.getMessage()。
     */
    private String validityMessage;
}
