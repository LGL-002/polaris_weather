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
import java.util.Map;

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

    // ==========================================================
    // 5. CoverageStore / Coverage（栅格图层）管理
    // ==========================================================

    /**
     * 上传 GeoTIFF 并创建 CoverageStore。
     *
     * <p>GeoServer REST API 的"一把梭"接口：
     * <pre>
     *   PUT /rest/workspaces/{ws}/coveragestores/{store}/file.geotiff
     *   Content-Type: image/tiff
     *   Body: GeoTIFF 二进制
     * </pre>
     *
     * <p>GeoServer 收到后会自动：
     * <ol>
     *     <li>在 data dir 里保存文件</li>
     *     <li>创建 CoverageStore（类型为 GeoTIFF）</li>
     *     <li>自动创建同名 Coverage（图层）</li>
     *     <li>解析栅格元数据（宽高、CRS、bbox）</li>
     * </ol>
     *
     * <p><b>幂等性</b>：如果 store 已存在，GeoServer 会返回 500。
     * 上层应保证 storeName 唯一（我们用 {@code raster_{id}} 命名）。
     *
     * @param workspace GeoServer workspace
     * @param storeName CoverageStore 名（同时会成为 layer 名）
     * @param content   GeoTIFF 文件字节
     */
    public void uploadCoverageStore(String workspace, String storeName, byte[] content) {
        try {
            restClient.put()
                    .uri("/rest/workspaces/{ws}/coveragestores/{store}/file.geotiff",
                            workspace, storeName)
                    .contentType(MediaType.valueOf("image/tiff"))
                    .body(content)
                    .retrieve()
                    .toBodilessEntity();
            log.info("CoverageStore 已创建: {}/{}", workspace, storeName);
        } catch (RestClientResponseException e) {
            throw new GeoServerException(
                    String.format("创建 CoverageStore 失败: %s/%s, HTTP %d, body=%s",
                            workspace, storeName, e.getStatusCode().value(), e.getResponseBodyAsString()),
                    e);
        }
    }

    /**
     * 查询 Coverage 元数据（宽高、CRS、bbox）。
     *
     * <p>GeoServer 返回 JSON 结构（截取关键字段）：
     * <pre>
     * {
     *   "coverage": {
     *     "name": "raster_1",
     *     "nativeCRS": "GEOGCS[...]",
     *     "srs": "EPSG:4326",
     *     "latLonBoundingBox": {
     *       "minx": 102.0, "miny": 29.0, "maxx": 105.0, "maxy": 32.0
     *     },
     *     "dimensions": [
     *       { "name": "x", "size": 1024 },
     *       { "name": "y", "size": 1024 }
     *     ]
     *   }
     * }
     * </pre>
     *
     * <p>我们只取 bbox 和 SRS。宽高从 dimensions 取。
     *
     * @return 元数据 Map（key: srs / minLon / minLat / maxLon / maxLat / width / height）
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getCoverageInfo(String workspace, String storeName,
                                               String coverageName) {
        try {
            Map<String, Object> body = restClient.get()
                    .uri("/rest/workspaces/{ws}/coveragestores/{store}/coverages/{cov}.json",
                            workspace, storeName, coverageName)
                    .retrieve()
                    .body(Map.class);

            if (body == null || !body.containsKey("coverage")) {
                throw new GeoServerException("Coverage 信息为空: " + coverageName);
            }

            Map<String, Object> coverage = (Map<String, Object>) body.get("coverage");
            Map<String, Object> result = new java.util.HashMap<>();

            // SRS
            result.put("srs", coverage.getOrDefault("srs", "EPSG:4326"));

            // BoundingBox
            Object bboxObj = coverage.get("latLonBoundingBox");
            if (bboxObj instanceof Map<?, ?> bbox) {
                result.put("minLon", bbox.get("minx"));
                result.put("minLat", bbox.get("miny"));
                result.put("maxLon", bbox.get("maxx"));
                result.put("maxLat", bbox.get("maxy"));
            }

            // Dimensions（宽高）
            Object dimsObj = coverage.get("dimensions");
            if (dimsObj instanceof List<?> dims) {
                for (Object d : dims) {
                    if (d instanceof Map<?, ?> dim) {
                        String name = String.valueOf(dim.get("name"));
                        Object size = dim.get("size");
                        if ("x".equalsIgnoreCase(name)) result.put("width", size);
                        if ("y".equalsIgnoreCase(name)) result.put("height", size);
                    }
                }
            }

            log.debug("Coverage 信息: {}/{} -> {}", workspace, coverageName, result);
            return result;

        } catch (RestClientResponseException e) {
            throw new GeoServerException(
                    "查询 Coverage 信息失败: " + workspace + "/" + coverageName, e);
        }
    }

    /**
     * 删除图层（含关联的 Coverage + CoverageStore）。
     *
     * <p>用 {@code recurse=true} 一次性清理整个 store 及其中的 coverage。
     */
    public void deleteCoverageStore(String workspace, String storeName) {
        try {
            restClient.delete()
                    .uri("/rest/workspaces/{ws}/coveragestores/{store}?recurse=true",
                            workspace, storeName)
                    .retrieve()
                    .toBodilessEntity();
            log.info("CoverageStore 已删除: {}/{}", workspace, storeName);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                log.info("CoverageStore 不存在，无需删除: {}/{}", workspace, storeName);
                return;
            }
            throw new GeoServerException("删除 CoverageStore 失败: " + storeName, e);
        }
    }

    /**
     * 更新 Coverage 的 title（显示名）。
     *
     * <p><b>为什么需要单独更新 title？</b>
     * GeoServer 的 Coverage 有两个名字：
     * <ul>
     *     <li>{@code name}：技术标识，WMS URL 里用，必须唯一且 URL 安全</li>
     *     <li>{@code title}：显示名，GeoServer 后台和 GetCapabilities 返回</li>
     * </ul>
     *
     * <p>我们上传时用 {@code raster_{id}} 做 name 保证唯一，
     * 但 title 应该设置成用户可读的中文名。
     *
     * <p>REST API：
     * <pre>
     *   PUT /rest/workspaces/{ws}/coveragestores/{store}/coverages/{cov}
     *   Body: {"coverage": {"title": "新标题"}}
     * </pre>
     *
     * <p>注意：Coverage 的 name 不能通过此接口修改，只能改 title 等元数据。
     */
    public void updateCoverageTitle(String workspace, String storeName,
                                    String coverageName, String title) {
        try {
            // JSON 请求体，简单对象，用 Map 构造避免引入额外 DTO
            String body = """
            {"coverage": {"title": "%s"}}
            """.formatted(escapeJson(title));

            restClient.put()
                    .uri("/rest/workspaces/{ws}/coveragestores/{store}/coverages/{cov}",
                            workspace, storeName, coverageName)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();

            log.info("Coverage title 已更新: {}/{} -> {}", workspace, coverageName, title);
        } catch (RestClientResponseException e) {
            throw new GeoServerException(
                    String.format("更新 Coverage title 失败: %s/%s, HTTP %d",
                            workspace, coverageName, e.getStatusCode().value()), e);
        }
    }

    /**
     * JSON 字符串转义：只处理必要的字符。
     *
     * <p>title 里可能有中文（UTF-8 直接传即可），
     * 需要转义的只有双引号、反斜杠、换行。
     */
    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
