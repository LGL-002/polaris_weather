package com.example.java_weather_system.infrastructure.filehandler.impl;

import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.infrastructure.filehandler.FileMetadata;
import com.example.java_weather_system.infrastructure.filehandler.FileTypeHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@Slf4j
public class GeoJsonFileHandler implements FileTypeHandler {

    private static final double MIN_LON = -180,MAX_LON = 180;
    private static final double MIN_LAT = -90,MAX_LAT = 90;
    /** GeoJSON 规范支持的全部几何类型 */
    private static final Set<String> ALLOWED_GEOM_TYPES = Set.of(
            "Point", "MultiPoint",
            "LineString", "MultiLineString",
            "Polygon", "MultiPolygon",
            "GeometryCollection"
    );
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean supports(String originalName, String contentType) {
        if (originalName == null) return false;
        String lower = originalName.toLowerCase();
        return lower.endsWith(".geojson") || lower.endsWith(".json");
    }

    @Override
    public String getType() {
        return "geojson";
    }

    @Override
    public FileMetadata validateAndParse(byte[] content, String originalName) {
        // ---------- 1. 解析 JSON ----------
        JsonNode root;
        try {
            root = objectMapper.readTree(content);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.INVALID_GEOJSON, "文件不是合法的 JSON");
        }

        // ---------- 2. 收集所有几何节点 + 计算 bbox ----------
        ParseContext ctx = new ParseContext();
        String rootType = root.path("type").asText();

        switch (rootType) {
            case "FeatureCollection" -> {
                JsonNode features = root.path("features");
                if (!features.isArray() || features.isEmpty()) {
                    throw new BusinessException(ResultCode.INVALID_GEOJSON, "FeatureCollection 为空");
                }
                for (JsonNode feature : features) {
                    collectGeometry(feature.path("geometry"), ctx);
                }
            }
            case "Feature" -> collectGeometry(root.path("geometry"), ctx);
            case "GeometryCollection" -> collectGeometry(root, ctx);
            default -> {
                if (!ALLOWED_GEOM_TYPES.contains(rootType)) {
                    throw new BusinessException(ResultCode.UNSUPPORTED_GEOMETRY_TYPE,
                            "不支持的顶层类型：" + rootType);
                }
                collectGeometry(root, ctx);
            }
        }

        if (ctx.featureCount == 0) {
            throw new BusinessException(ResultCode.INVALID_GEOJSON, "文件中没有有效几何");
        }

        // ---------- 3. 校验 bbox ----------
        checkBbox(ctx.bbox);

        // ---------- 4. 提取规范化裸几何 ----------
        String normalizedGeometry = buildNormalizedGeometry(ctx.geometries);

        log.info("GeoJSON 解析成功：geomType={}, features={}, bbox=[{}, {}, {}, {}]",
                ctx.mergedGeomType, ctx.featureCount,
                ctx.bbox[0], ctx.bbox[1], ctx.bbox[2], ctx.bbox[3]);

        return FileMetadata.builder()
                .type("geojson")
                .geomType(ctx.mergedGeomType)
                .bbox(ctx.bbox)
                .featureCount(ctx.featureCount)
                .normalizedGeometry(normalizedGeometry)
                .build();
    }

    // ==========================================================
    // 几何收集
    // ==========================================================

    /**
     * 递归收集几何节点：
     * <ul>
     *     <li>记录几何类型</li>
     *     <li>遍历坐标更新 bbox</li>
     *     <li>把裸几何加入列表（用于后续合并）</li>
     * </ul>
     */
    private void collectGeometry(JsonNode geom, ParseContext ctx) {
        if (geom == null || geom.isMissingNode() || geom.isNull()) return;

        String type = geom.path("type").asText();
        if (!ALLOWED_GEOM_TYPES.contains(type)) {
            throw new BusinessException(ResultCode.UNSUPPORTED_GEOMETRY_TYPE,
                    "不支持的几何类型：" + type);
        }

        if ("GeometryCollection".equals(type)) {
            JsonNode geometries = geom.path("geometries");
            if (geometries.isArray()) {
                for (JsonNode child : geometries) {
                    collectGeometry(child, ctx);
                }
            }
            return;
        }

        ctx.mergeGeomType(type);
        traverse(geom.path("coordinates"), ctx.bbox);
        ctx.featureCount++;
        ctx.geometries.add(geom);
    }

    /**
     * 递归遍历坐标数组，更新 bbox。
     *
     * <p>坐标嵌套层级：
     * <pre>
     * Point        [lon, lat]
     * LineString   [[lon, lat], ...]
     * Polygon      [[[lon, lat], ...], ...]
     * MultiPolygon [[[[lon, lat], ...], ...], ...]
     * </pre>
     */
    private void traverse(JsonNode node, double[] bbox) {
        if (node == null || !node.isArray()) return;

        if (node.size() >= 2 && node.get(0).isNumber() && node.get(1).isNumber()) {
            double lon = node.get(0).asDouble();
            double lat = node.get(1).asDouble();
            bbox[0] = Math.min(bbox[0], lon);
            bbox[1] = Math.min(bbox[1], lat);
            bbox[2] = Math.max(bbox[2], lon);
            bbox[3] = Math.max(bbox[3], lat);
        } else {
            for (JsonNode child : node) {
                traverse(child, bbox);
            }
        }
    }

    private void checkBbox(double[] bbox) {
        if (bbox[0] < MIN_LON || bbox[2] > MAX_LON
                || bbox[1] < MIN_LAT || bbox[3] > MAX_LAT) {
            throw new BusinessException(ResultCode.INVALID_COORDINATE_RANGE,
                    String.format("坐标越界：bbox=[%f, %f, %f, %f]",
                            bbox[0], bbox[1], bbox[2], bbox[3]));
        }
    }

    // ==========================================================
    // 规范化几何构建
    // ==========================================================

    /**
     * 从收集到的几何列表构建"规范化裸几何"。
     *
     * <p>规则：
     * <ul>
     *     <li>1 个几何 → 原样返回</li>
     *     <li>多个同族几何（如 Polygon + MultiPolygon）→ 合并为对应 Multi 类型</li>
     *     <li>多个不同族几何 → GeometryCollection</li>
     * </ul>
     */
    private String buildNormalizedGeometry(List<JsonNode> geometries) {
        if (geometries.isEmpty()) return null;

        // 单几何：原样返回
        if (geometries.size() == 1) {
            return geometries.get(0).toString();
        }

        // 多几何：先归一化判断是否同族
        Set<String> normalizedTypes = new HashSet<>();
        for (JsonNode g : geometries) {
            normalizedTypes.add(normalizeGeomType(g.path("type").asText()));
        }

        if (normalizedTypes.size() == 1) {
            String multiType = normalizedTypes.iterator().next();
            // MultiPoint / MultiLineString / MultiPolygon 才可合并
            if (multiType.startsWith("Multi")) {
                return buildMergedGeometry(multiType, geometries);
            }
        }

        // 不同族 → GeometryCollection
        return buildGeometryCollection(geometries);
    }

    /**
     * 合并同族几何为 Multi 类型。
     *
     * <p>无论输入是单类型（Polygon）还是多类型（MultiPolygon），
     * 统一展开后放入 Multi 的 coordinates。
     */
    private String buildMergedGeometry(String multiType, List<JsonNode> geometries) {
        ObjectNode result = objectMapper.createObjectNode();
        result.put("type", multiType);
        ArrayNode coordinates = result.putArray("coordinates");

        for (JsonNode geom : geometries) {
            String type = geom.path("type").asText();
            JsonNode coords = geom.path("coordinates");

            if (type.equals(multiType)) {
                // 已经是 Multi 类型 → 展开每个子几何
                for (JsonNode sub : coords) {
                    coordinates.add(sub);
                }
            } else {
                // 单类型 → 整体加入
                coordinates.add(coords);
            }
        }
        return result.toString();
    }

    /**
     * 混合类型 → GeometryCollection。
     */
    private String buildGeometryCollection(List<JsonNode> geometries) {
        ObjectNode result = objectMapper.createObjectNode();
        result.put("type", "GeometryCollection");
        ArrayNode geoms = result.putArray("geometries");
        for (JsonNode g : geometries) {
            geoms.add(g);
        }
        return result.toString();
    }

    /**
     * 把几何类型归一化到"多"形态。
     *
     * <p>Point / MultiPoint → MultiPoint，以此类推。
     * GeometryCollection 保持原样。
     */
    private static String normalizeGeomType(String type) {
        return switch (type) {
            case "Point", "MultiPoint"              -> "MultiPoint";
            case "LineString", "MultiLineString"    -> "MultiLineString";
            case "Polygon", "MultiPolygon"          -> "MultiPolygon";
            default                                  -> type;  // GeometryCollection 等
        };
    }

    // ==========================================================
    // 解析上下文
    // ==========================================================

    private static class ParseContext {
        final double[] bbox = {
                Double.MAX_VALUE, Double.MAX_VALUE,
                -Double.MAX_VALUE, -Double.MAX_VALUE
        };
        final List<JsonNode> geometries = new ArrayList<>();
        int featureCount = 0;
        String mergedGeomType = null;

        /**
         * 合并几何类型。
         *
         * <p><b>关键</b>：先把类型归一化到"多"形态，再判断是否同族。
         * 否则 Polygon + MultiPolygon 的常见混布会被误判为 GeometryCollection。
         */
        void mergeGeomType(String type) {
            String normalized = normalizeGeomType(type);
            if (mergedGeomType == null) {
                mergedGeomType = normalized;
            } else if (!mergedGeomType.equals(normalized)) {
                mergedGeomType = "GeometryCollection";
            }
        }
    }
}
