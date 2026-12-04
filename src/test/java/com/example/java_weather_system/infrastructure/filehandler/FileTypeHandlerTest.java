package com.example.java_weather_system.infrastructure.filehandler;

import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.infrastructure.filehandler.impl.CsvFileHandler;
import com.example.java_weather_system.infrastructure.filehandler.impl.GeoJsonFileHandler;
import com.example.java_weather_system.infrastructure.filehandler.impl.RasterFileHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * 三个文件处理器的格式校验单元测试（纯单元，不启动 Spring）。
 *
 * <p>测试边界与架构约定一致：处理器只负责「格式是否合法」，不负责业务规则
 * （例如"边界只能是 Polygon"这种约束在业务 Service 层）。
 *
 * <p>覆盖重点：
 * <ul>
 *     <li>GeoJSON：FeatureCollection / 单 Feature / 多几何合并 / 坐标越界 / 空文件</li>
 *     <li>CSV：表头别名、BOM、CRLF、缺必需列、只有表头</li>
 *     <li>GeoTIFF：magic number 大小端、文件过小</li>
 *     <li>注册表：按文件名正向选择、按类型反向查找、未知类型报错</li>
 * </ul>
 */
class FileTypeHandlerTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================================================================
    // GeoJSON
    // ==================================================================

    @Nested
    @DisplayName("GeoJsonFileHandler")
    class GeoJsonTests {

        private final GeoJsonFileHandler handler = new GeoJsonFileHandler();

        private byte[] bytes(String text) {
            return text.getBytes(StandardCharsets.UTF_8);
        }

        @Test
        @DisplayName("支持 .geojson / .json，不认 .csv / 空文件名")
        void supports_should_match_extension() {
            assertThat(handler.supports("a.geojson", null)).isTrue();
            assertThat(handler.supports("A.JSON", null)).isTrue();
            assertThat(handler.supports("a.csv", null)).isFalse();
            assertThat(handler.supports(null, null)).isFalse();
        }

        @Test
        @DisplayName("FeatureCollection 两个 Polygon → 合并为 MultiPolygon，bbox 覆盖全部坐标")
        void feature_collection_should_merge_to_multipolygon() throws Exception {
            String json = """
                    {"type":"FeatureCollection","features":[
                      {"type":"Feature","geometry":{"type":"Polygon","coordinates":[[[100,30],[101,30],[101,31],[100,31],[100,30]]]}},
                      {"type":"Feature","geometry":{"type":"Polygon","coordinates":[[[110,40],[111,40],[111,41],[110,41],[110,40]]]}}
                    ]}
                    """;

            FileMetadata meta = handler.validateAndParse(bytes(json), "two.geojson");

            assertThat(meta.getType()).isEqualTo("geojson");
            assertThat(meta.getFeatureCount()).isEqualTo(2);
            assertThat(meta.getGeomType()).isEqualTo("MultiPolygon");
            assertThat(meta.getBbox()).containsExactly(100.0, 30.0, 111.0, 41.0);

            // 规范化产物必须是「裸几何」，不能是 FeatureCollection——
            // ST_GeomFromGeoJSON 只接受裸几何
            JsonNode geom = objectMapper.readTree(meta.getNormalizedGeometry());
            assertThat(geom.path("type").asText()).isEqualTo("MultiPolygon");
            assertThat(geom.path("coordinates")).hasSize(2);
        }

        @Test
        @DisplayName("单个 Feature → 原样返回单几何")
        void single_feature_should_keep_original_geometry() throws Exception {
            String json = """
                    {"type":"Feature","geometry":{"type":"Point","coordinates":[116.4,39.9]}}
                    """;

            FileMetadata meta = handler.validateAndParse(bytes(json), "p.geojson");

            assertThat(meta.getFeatureCount()).isEqualTo(1);
            assertThat(meta.getGeomType()).isEqualTo("MultiPoint");
            assertThat(meta.getBbox()).containsExactly(116.4, 39.9, 116.4, 39.9);
            assertThat(objectMapper.readTree(meta.getNormalizedGeometry()).path("type").asText())
                    .isEqualTo("Point");
        }

        @Test
        @DisplayName("非法 JSON → INVALID_GEOJSON")
        void invalid_json_should_throw() {
            BusinessException ex = catchThrowableOfType(
                    () -> handler.validateAndParse(bytes("not a json"), "bad.geojson"),
                    BusinessException.class);

            assertThat(ex).isNotNull();
            assertThat(ex.getCode()).isEqualTo(ResultCode.INVALID_GEOJSON.getCode());
        }

        @Test
        @DisplayName("空 FeatureCollection → INVALID_GEOJSON")
        void empty_feature_collection_should_throw() {
            BusinessException ex = catchThrowableOfType(
                    () -> handler.validateAndParse(
                            bytes("{\"type\":\"FeatureCollection\",\"features\":[]}"), "empty.geojson"),
                    BusinessException.class);

            assertThat(ex.getCode()).isEqualTo(ResultCode.INVALID_GEOJSON.getCode());
        }

        @Test
        @DisplayName("坐标越界（经度 200）→ INVALID_COORDINATE_RANGE")
        void out_of_range_coordinate_should_throw() {
            String json = """
                    {"type":"Feature","geometry":{"type":"Polygon","coordinates":[[[200,30],[201,30],[201,31],[200,31],[200,30]]]}}
                    """;

            BusinessException ex = catchThrowableOfType(
                    () -> handler.validateAndParse(bytes(json), "bad-range.geojson"),
                    BusinessException.class);

            assertThat(ex.getCode()).isEqualTo(ResultCode.INVALID_COORDINATE_RANGE.getCode());
        }

        @Test
        @DisplayName("不支持的顶层几何类型（Circle）→ UNSUPPORTED_GEOMETRY_TYPE")
        void unsupported_geometry_type_should_throw() {
            BusinessException ex = catchThrowableOfType(
                    () -> handler.validateAndParse(
                            bytes("{\"type\":\"Circle\",\"coordinates\":[0,0]}"), "c.geojson"),
                    BusinessException.class);

            assertThat(ex.getCode()).isEqualTo(ResultCode.UNSUPPORTED_GEOMETRY_TYPE.getCode());
        }
    }

    // ==================================================================
    // CSV
    // ==================================================================

    @Nested
    @DisplayName("CsvFileHandler")
    class CsvTests {

        private final CsvFileHandler handler = new CsvFileHandler();

        private byte[] bytes(String text) {
            return text.getBytes(StandardCharsets.UTF_8);
        }

        @Test
        @DisplayName("支持 .csv，不认 .txt")
        void supports_should_match_extension() {
            assertThat(handler.supports("data.CSV", null)).isTrue();
            assertThat(handler.supports("data.txt", null)).isFalse();
            assertThat(handler.supports(null, null)).isFalse();
        }

        @Test
        @DisplayName("正常表头 → 返回规范化列集合，忽略未知列")
        void valid_header_should_be_parsed() {
            byte[] content = bytes("observed_at,temperature,unknown_col\n2026-08-01 12:00,25,xx\n");

            FileMetadata meta = handler.validateAndParse(content, "ok.csv");

            assertThat(meta.getType()).isEqualTo("csv");
            @SuppressWarnings("unchecked")
            Set<String> headers = (Set<String>) meta.getExtra().get("headers");
            assertThat(headers).containsExactlyInAnyOrder("observed_at", "temperature");
        }

        @Test
        @DisplayName("中文别名表头（时间/温度）→ 规范化后通过")
        void chinese_alias_header_should_pass() {
            byte[] content = bytes("时间,温度\n2026-08-01 12:00,25\n");

            FileMetadata meta = handler.validateAndParse(content, "cn.csv");

            @SuppressWarnings("unchecked")
            Set<String> headers = (Set<String>) meta.getExtra().get("headers");
            assertThat(headers).contains("observed_at", "temperature");
        }

        @Test
        @DisplayName("带 BOM + CRLF（Excel 导出常见）→ 不应把 BOM 当成列名一部分")
        void bom_and_crlf_should_be_handled() {
            byte[] content = ("\ufeffobserved_at,temperature\r\n2026-08-01 12:00,25\r\n")
                    .getBytes(StandardCharsets.UTF_8);

            FileMetadata meta = handler.validateAndParse(content, "excel.csv");

            @SuppressWarnings("unchecked")
            Set<String> headers = (Set<String>) meta.getExtra().get("headers");
            assertThat(headers).contains("observed_at", "temperature");
        }

        @Test
        @DisplayName("缺少 observed_at → CSV_INVALID_HEADER")
        void missing_observed_at_should_throw() {
            BusinessException ex = catchThrowableOfType(
                    () -> handler.validateAndParse(bytes("temperature\n25\n"), "bad.csv"),
                    BusinessException.class);

            assertThat(ex.getCode()).isEqualTo(ResultCode.CSV_INVALID_HEADER.getCode());
        }

        @Test
        @DisplayName("只有 observed_at 一列 → CSV_INVALID_HEADER（至少一个数据列）")
        void only_time_column_should_throw() {
            BusinessException ex = catchThrowableOfType(
                    () -> handler.validateAndParse(bytes("observed_at\n2026-08-01\n"), "bad.csv"),
                    BusinessException.class);

            assertThat(ex.getCode()).isEqualTo(ResultCode.CSV_INVALID_HEADER.getCode());
        }

        @Test
        @DisplayName("空文件 → CSV_EMPTY；只有表头无换行 → CSV_EMPTY")
        void empty_file_should_throw() {
            assertThat(catchThrowableOfType(
                    () -> handler.validateAndParse(new byte[0], "empty.csv"),
                    BusinessException.class).getCode())
                    .isEqualTo(ResultCode.CSV_EMPTY.getCode());

            assertThat(catchThrowableOfType(
                    () -> handler.validateAndParse(bytes("observed_at,temperature"), "header-only.csv"),
                    BusinessException.class).getCode())
                    .isEqualTo(ResultCode.CSV_EMPTY.getCode());
        }
    }

    // ==================================================================
    // GeoTIFF
    // ==================================================================

    @Nested
    @DisplayName("RasterFileHandler")
    class RasterTests {

        private final RasterFileHandler handler = new RasterFileHandler();

        /** 造一个合法 TIFF：前 4 字节 magic number + 填充到指定长度 */
        private byte[] tiff(int size, boolean littleEndian) {
            byte[] bytes = new byte[size];
            if (littleEndian) {
                bytes[0] = 0x49; bytes[1] = 0x49; bytes[2] = 0x2A; bytes[3] = 0x00;
            } else {
                bytes[0] = 0x4D; bytes[1] = 0x4D; bytes[2] = 0x00; bytes[3] = 0x2A;
            }
            return bytes;
        }

        @Test
        @DisplayName("支持 .tif / .tiff，不认 .png")
        void supports_should_match_extension() {
            assertThat(handler.supports("dem.tif", null)).isTrue();
            assertThat(handler.supports("dem.TIFF", null)).isTrue();
            assertThat(handler.supports("dem.png", null)).isFalse();
        }

        @Test
        @DisplayName("小端 TIFF 头 → 通过，类型 geotiff")
        void little_endian_tiff_should_pass() {
            FileMetadata meta = handler.validateAndParse(tiff(2048, true), "dem.tif");

            assertThat(meta.getType()).isEqualTo("geotiff");
            assertThat(meta.getGeomType()).isEqualTo("Raster");
        }

        @Test
        @DisplayName("大端 TIFF 头（MM\\0*）→ 同样通过")
        void big_endian_tiff_should_pass() {
            assertThat(handler.validateAndParse(tiff(2048, false), "dem.tif").getType())
                    .isEqualTo("geotiff");
        }

        @Test
        @DisplayName("文件小于 1KB → PARAM_ERROR")
        void too_small_should_throw() {
            BusinessException ex = catchThrowableOfType(
                    () -> handler.validateAndParse(tiff(100, true), "small.tif"),
                    BusinessException.class);

            assertThat(ex.getCode()).isEqualTo(ResultCode.PARAM_ERROR.getCode());
        }

        @Test
        @DisplayName("magic number 不对 → PARAM_ERROR")
        void wrong_magic_number_should_throw() {
            byte[] fake = new byte[2048];   // 全 0，不是 TIFF

            BusinessException ex = catchThrowableOfType(
                    () -> handler.validateAndParse(fake, "fake.tif"),
                    BusinessException.class);

            assertThat(ex.getCode()).isEqualTo(ResultCode.PARAM_ERROR.getCode());
        }
    }

    // ==================================================================
    // 注册表
    // ==================================================================

    @Nested
    @DisplayName("FileTypeHandlerRegistry")
    class RegistryTests {

        private final FileTypeHandlerRegistry registry = new FileTypeHandlerRegistry(List.of(
                new GeoJsonFileHandler(), new CsvFileHandler(), new RasterFileHandler()));

        @Test
        @DisplayName("按文件名正向选择处理器")
        void resolve_should_pick_handler_by_name() {
            assertThat(registry.resolve("a.geojson", null).getType()).isEqualTo("geojson");
            assertThat(registry.resolve("a.csv", "text/csv").getType()).isEqualTo("csv");
            assertThat(registry.resolve("a.tif", null).getType()).isEqualTo("geotiff");
        }

        @Test
        @DisplayName("未知扩展名 → FILE_TYPE_NOT_SUPPORTED")
        void resolve_unknown_should_throw() {
            BusinessException ex = catchThrowableOfType(
                    () -> registry.resolve("a.xlsx", null), BusinessException.class);

            assertThat(ex.getCode()).isEqualTo(ResultCode.FILE_TYPE_NOT_SUPPORTED.getCode());
        }

        @Test
        @DisplayName("按类型标识反向查找（下载 / 删除链路用）")
        void getByType_should_find_handler() {
            assertThat(registry.getByType("csv")).isInstanceOf(CsvFileHandler.class);
            assertThat(catchThrowableOfType(
                    () -> registry.getByType("unknown"), BusinessException.class).getCode())
                    .isEqualTo(ResultCode.FILE_TYPE_NOT_SUPPORTED.getCode());
        }
    }
}
