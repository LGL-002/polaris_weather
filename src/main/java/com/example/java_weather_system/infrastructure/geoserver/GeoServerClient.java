package com.example.java_weather_system.infrastructure.geoserver;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;

/**
 * GeoServer REST API 封装。
 *
 * <p>设计原则：
 * <ol>
 *     <li><b>幂等</b>：ensureXxx 方法可重复调用，已存在时静默返回</li>
 *     <li><b>不抛 4xx 给上层</b>：把 HTTP 异常转成有意义的业务异常或日志</li>
 *     <li><b>薄封装</b>：只包装 REST 调用，不做业务逻辑</li>
 * </ol>
 *
 * <p>文档参考：<a href="https://docs.geoserver.org/latest/en/user/rest/index.html">
 * GeoServer REST API</a>
 */
@Component
@Slf4j
public class GeoServerClient {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final GeoServerConfig config;
    private final RestClient restClient;

    public GeoServerClient(GeoServerConfig config) {
        this.config = config;

        this.restClient = RestClient.builder()
                .baseUrl(config.getUrl())
                .defaultHeaders(headers -> headers.setBasicAuth(
                        config.getUser(), config.getPassword()))
                .build();

        log.info("GeoServerClient 初始化: url={}, workspace={}",
                config.getUrl(), config.getWorkspace());
    }

    // ==========================================================
    // 1. 探测 GeoServer 是否可达
    // ==========================================================

    /**
     * 探测 GeoServer 服务是否可用。
     *
     * <p>用途：启动时先探活，避免后续每一步都报连接错误。
     *
     * @return true 表示可以连接
     */
    public boolean ping() {
        try {
            restClient.get()
                    .uri("/rest/about/version")
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (Exception e) {
            log.warn("GeoServer 无法连接: {}", e.getMessage());
            return false;
        }
    }

    // ==========================================================
    // 2. workspace 管理
    // ==========================================================

    /**
     * 确保 workspace 存在（幂等）。
     *
     * <p>实现：先 GET 探测，404 才 POST 创建。
     * 避免依赖 GeoServer 对重复创建的响应码（不同版本返回 409/500 不一致）。
     */
    public void ensureWorkspace(String workspace) {
        if (workspaceExists(workspace)) {
            log.info("Workspace 已存在: {}", workspace);
            return;
        }

        // 改用 JSON
        String body = """
            {"workspace": {"name": "%s"}}
            """.formatted(workspace);

        try {
            restClient.post()
                    .uri("/rest/workspaces")
                    .contentType(MediaType.APPLICATION_JSON)     // ← 改成 JSON
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Workspace 已创建: {}", workspace);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 409) {
                log.info("Workspace 已被并发创建: {}", workspace);
                return;
            }
            // 打印响应体，500 时能看到 GeoServer 的具体错误
            log.error("创建 workspace 失败: status={}, body={}",
                    e.getStatusCode(), e.getResponseBodyAsString());
            throw new GeoServerException("创建 workspace 失败: " + workspace, e);
        }
    }

    /**
     * 判断 workspace 是否存在。
     */
    public boolean workspaceExists(String workspace) {
        try {
            restClient.get()
                    .uri("/rest/workspace/{ws}" , workspace)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        }catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND){
                return false;
            }
            throw new GeoServerException("探测 workspace 失败: " + workspace, e);
        }
    }

    /**
     * 删除 workspace（含其中所有资源）。仅测试用。
     */
    public void deleteWorkspace(String workspace) {
        try {
            restClient.delete()
                    .uri("/rest/workspaces/{ws}?recurse=true", workspace)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Workspace 已删除: {}", workspace);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                log.info("Workspace 不存在，无需删除: {}", workspace);
                return;
            }
            throw new GeoServerException("删除 workspace 失败: " + workspace, e);
        }
    }

    // ==========================================================
    // 3. 图层查询
    // ==========================================================

    /**
     * 列出 workspace 下所有图层名。
     *
     * <p>GeoServer 返回的 JSON 有三种形态，必须全部兼容：
     * <ul>
     *     <li>空 workspace：{@code {"layers": ""}}</li>
     *     <li>单图层：{@code {"layers": {"layer": {"name": "..."}}}}</li>
     *     <li>多图层：{@code {"layers": {"layer": [{"name": "..."}, ...]}}}</li>
     * </ul>
     */
    public List<String> listLayerNames(String workspace) {
        try {
            String json = restClient.get()
                    .uri("/rest/workspaces/{ws}/layers", workspace)
                    .retrieve()
                    .body(String.class);

            if (json == null || json.isBlank()) {
                return List.of();
            }

            JsonNode root = objectMapper.readTree(json);
            JsonNode layersNode = root.path("layers");

            // 场景1：空 workspace → "layers": ""
            if (layersNode.isMissingNode() || layersNode.isNull()
                    || layersNode.isTextual()) {
                return List.of();
            }

            JsonNode layerNode = layersNode.path("layer");
            if (layerNode.isMissingNode() || layerNode.isNull()
                    || layerNode.isTextual()) {
                return List.of();
            }

            // 场景2：多图层 → "layer": [ {...}, ... ]
            if (layerNode.isArray()) {
                List<String> result = new ArrayList<>();
                for (JsonNode item : layerNode) {
                    JsonNode nameNode = item.path("name");
                    if (nameNode.isTextual()) {
                        result.add(nameNode.asText());
                    }
                }
                return result;
            }

            // 场景3：单图层 → "layer": { "name": "..." }
            if (layerNode.isObject()) {
                JsonNode nameNode = layerNode.path("name");
                if (nameNode.isTextual()) {
                    return List.of(nameNode.asText());
                }
            }

            return List.of();

        } catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                log.warn("Workspace 不存在: {}", workspace);
                return List.of();
            }
            throw new GeoServerException("列出图层失败: " + workspace, e);
        } catch (Exception e) {
            log.warn("解析图层列表失败，返回空列表: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * 判断某个图层是否已发布。
     */
    public boolean layerExists(String workspace, String layerName) {
        String fullName = layerName.contains(":") ? layerName : workspace + ":" + layerName;
        try {
            restClient.get()
                    .uri("/rest/layers/{name}", fullName)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                return false;
            }
            throw new GeoServerException("探测图层失败: " + fullName, e);
        }
    }

    // ==========================================================
    // 4. URL 生成
    // ==========================================================

    /**
     * 生成 WMS 服务地址（不含参数）。
     *
     * <p>前端拿到后自行拼 {@code ?SERVICE=WMS&...}。
     */
    public String buildWmsUrl(String workspace) {
        return config.getUrl() + "/" + workspace + "/wms";
    }
}
