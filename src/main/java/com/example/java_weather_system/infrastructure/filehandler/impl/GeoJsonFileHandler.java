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

@Component
@Slf4j
public class GeoJsonFileHandler implements FileTypeHandler {

    private static final double MIN_LON = -180;
    private static final double MAX_LON = 180;
    private static final double MIN_LAT = -90;
    private static final double MAX_LAT = 90;
    private final ObjectMapper objectMapper;

    GeoJsonFileHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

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
        // 1.解析成树
        JsonNode root = readTree(content, originalName);
        // 2.读顶层 type
        String type = root.path("type").asText();

        // 3.准备空 bbox
        double[] bbox = initBbox();
        int featureCount;

        switch (type){
            case "FeatureCollection" -> featureCount = parseFeatureCollection(root, bbox);
            case "Feature" -> featureCount = parseFeature(root, bbox);
            case "Polygon","MultiPolygon" -> {
                traverse(root.path("coordinates"),bbox);
                featureCount = 1;
            }
            default -> throw new BusinessException(ResultCode.UNSUPPORTED_GEOMETRY_TYPE);
        }
        // 4.校验 bbox坐标范围
        checkBbox(bbox);

        //5.提取规范化几何
        String normalizedGeometry = extractGeometry(root, type);

        return FileMetadata.builder()
                .type("geojson")
                .geomType("MultiPolygon")
                .bbox(bbox)
                .featureCount(featureCount)
                .normalizedGeometry(normalizedGeometry)
                .build();
    }

    // 内部方法，用于处理 GeoJSON 文件
    // 1.把字节数组转换成 JsonNode 树结构
    private JsonNode readTree(byte[] content,String originalName) {
        try {
            return objectMapper.readTree(content);
        } catch (Exception e) {
            log.warn("JSON 解析失败：file={}", originalName, e);
            throw new BusinessException(ResultCode.INVALID_GEOJSON);
        }
    }

    // 2.处理要素集合
    private int parseFeatureCollection(JsonNode root , double[] bbox){
        JsonNode features = root.path("features");
        if (!features.isArray() || features.isEmpty()){
            throw new BusinessException(ResultCode.INVALID_GEOJSON);
        }
        int count =0;
        for (JsonNode feature : features){
            JsonNode geom = feature.path("geometry");
            checkGeomType(geom);
            traverse(geom.path("coordinates"),bbox);
            count++;
        }
        return count;
    }
    // 3.处理单个要素
    private int parseFeature(JsonNode root , double[] bbox){
        JsonNode geom = root.path("geometry");
        checkGeomType(geom);
        traverse(geom.path("coordinates"),bbox);
        return 1;
    }
    // 4.几何类型白名单
    private void checkGeomType(JsonNode geom){
        String type = geom.path("type").asText();
        if (!"Polygon".equals(type) && !"MultiPolygon".equals(type)){
            throw new BusinessException(ResultCode.UNSUPPORTED_GEOMETRY_TYPE);
        }
    }
    // 5.初始化"反向"范围
    private double[] initBbox(){
        return new double[]{
                Double.MAX_VALUE,Double.MAX_VALUE,
                -Double.MAX_VALUE,-Double.MAX_VALUE
        };
    }
    // 6.递归遍历坐标
    private void traverse(JsonNode node,double[] bbox){
        if (node == null || !node.isArray())return;
        if (node.size() >=2 && node.get(0).isNumber() && node.get(1).isNumber()){
            double lon = node.get(0).asDouble();
            double lat = node.get(1).asDouble();
            bbox[0] =Math.min(bbox[0],lon);
            bbox[1] =Math.min(bbox[1],lat);
            bbox[2] =Math.max(bbox[2],lon);
            bbox[3] =Math.max(bbox[3],lat);
            return;
        }
        for (JsonNode child : node){
            traverse(child,bbox);
        }
    }
    // 7.最终校验
    private void checkBbox(double[] bbox){
        if (bbox[0] ==Double.MAX_VALUE){
            throw new BusinessException(ResultCode.INVALID_GEOJSON);
        }
        if (bbox[0] < MIN_LON || bbox[2] > MAX_LON || bbox[1] < MIN_LAT || bbox[3] > MAX_LAT){
            throw new BusinessException(ResultCode.INVALID_COORDINATE_RANGE);
        }
    }
    // ★ 新增方法：把三种顶层结构都规范化成 MultiPolygon 的 GeoJSON
    private String extractGeometry(JsonNode root, String topType) {
        ArrayNode polygons = objectMapper.createArrayNode();  // 收集所有 Polygon 的 coordinates

        switch (topType) {
            case "FeatureCollection" -> {
                for (JsonNode feature : root.path("features")) {
                    collectFromGeometry(feature.path("geometry"), polygons);
                }
            }
            case "Feature" -> collectFromGeometry(root.path("geometry"), polygons);
            case "Polygon" -> polygons.add(root.path("coordinates"));
            case "MultiPolygon" -> {
                for (JsonNode poly : root.path("coordinates")) {
                    polygons.add(poly);
                }
            }
            default -> throw new BusinessException(ResultCode.UNSUPPORTED_GEOMETRY_TYPE);
        }

        // 拼成 MultiPolygon 结构
        ObjectNode result = objectMapper.createObjectNode();
        result.put("type", "MultiPolygon");
        result.set("coordinates", polygons);
        return result.toString();
    }

    // 从单个 geometry 节点收集坐标
    private void collectFromGeometry(JsonNode geom, ArrayNode polygons) {
        String t = geom.path("type").asText();
        if ("Polygon".equals(t)) {
            polygons.add(geom.path("coordinates"));
        } else if ("MultiPolygon".equals(t)) {
            for (JsonNode poly : geom.path("coordinates")) {
                polygons.add(poly);
            }
        } else {
            throw new BusinessException(ResultCode.UNSUPPORTED_GEOMETRY_TYPE);
        }
    }
}
