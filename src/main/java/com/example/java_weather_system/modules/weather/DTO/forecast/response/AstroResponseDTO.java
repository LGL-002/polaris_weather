package com.example.java_weather_system.modules.weather.DTO.forecast.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

//天文数据
@Data
@Builder
@NoArgsConstructor   // ← 必须添加
@AllArgsConstructor  // ← 必须添加（配合 @Builder）
@JsonIgnoreProperties(ignoreUnknown = true)  // 忽略未知字段，增强健壮性
public class AstroResponseDTO {
    private OffsetDateTime sunrise;//日出
    private OffsetDateTime sunset;//日落
    private OffsetDateTime moonrise;//月出
    private OffsetDateTime moonset;//月落
    private String moonPhase;//月相
}
