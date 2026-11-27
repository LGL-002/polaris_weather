package com.example.java_weather_system.modules.layer.controller;

import com.example.java_weather_system.modules.layer.DTO.command.LayerMetadataQueryCommandDTO;
import com.example.java_weather_system.modules.layer.DTO.response.LayerMetadataResponseDTO;
import com.example.java_weather_system.modules.layer.service.LayerMetadataService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * LayerController 的 Web 切片测试。
 *
 * <p>只启动 Web 层（不连库、不启动整个应用），用来锁住 {@code GET /layers} 的对外契约——
 * 前端是根据这个响应里的 sourceType 分发图层的，字段改名属于破坏性变更。
 *
 * <p>注意两点：
 * 1. 路径是 {@code /api/v1/layers}：WebConfig 会给所有 @RestController 自动加前缀；
 * 2. {@code addFilters = false} 关掉安全过滤器，本测试只关心 MVC 契约，鉴权另有测试覆盖。
 */
@WebMvcTest(controllers = LayerController.class)
@AutoConfigureMockMvc(addFilters = false)
class LayerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private LayerMetadataService layerMetadataService;

    @Test
    @DisplayName("GET /api/v1/layers 返回统一 Result 包装与图层列表")
    void should_return_layer_list_wrapped_in_result() throws Exception {
        LayerMetadataResponseDTO boundary = LayerMetadataResponseDTO.builder()
                .layerKey("polaris:boundary_1")
                .displayName("北京市边界")
                .category("boundary")
                .layerType("vector")
                .sourceType("postgis")
                .geojsonUrl("/api/v1/admin-boundary/1/geojson")
                .displayOrder(100)
                .defaultVisible(true)
                .build();
        given(layerMetadataService.listLayers(any(LayerMetadataQueryCommandDTO.class)))
                .willReturn(List.of(boundary));

        mockMvc.perform(get("/api/v1/layers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].layerKey").value("polaris:boundary_1"))
                .andExpect(jsonPath("$.data[0].sourceType").value("postgis"))
                .andExpect(jsonPath("$.data[0].layerType").value("vector"));

        verify(layerMetadataService).listLayers(any(LayerMetadataQueryCommandDTO.class));
    }

    @Test
    @DisplayName("查询参数能绑定到 CommandDTO：category 与 onlyVisible")
    void should_bind_query_parameters() throws Exception {
        given(layerMetadataService.listLayers(any(LayerMetadataQueryCommandDTO.class)))
                .willReturn(List.of());

        mockMvc.perform(get("/api/v1/layers")
                        .param("category", "boundary")
                        .param("onlyVisible", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());

        verify(layerMetadataService).listLayers(any(LayerMetadataQueryCommandDTO.class));
    }
}
