package com.example.java_weather_system.modules.boundary.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.java_weather_system.modules.boundary.entity.AdminBoundary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link AdminBoundaryMapper} 手写 SQL 的集成测试。
 *
 * <p>为什么必须用真实 PostGIS 容器：这些 SQL 的正确性完全依赖 PostGIS 函数语义
 * （{@code ST_Intersects} 是否包含边界线、{@code ::geography} 面积单位、
 * bbox 两级过滤的假阳性剔除），H2 / Mock 都测不出来。
 *
 * <p>测试数据设计（三条边界）：
 * <pre>
 *   A「内部边界」   (116,39)-(117,40)                  → 框选命中，点包含命中
 *   B「远处边界」   (0,0)-(1,1)                        → 框选/点包含都落空
 *   C「甜甜圈边界」 外环(95,25)-(125,45)，内洞(99,29)-(121,41)
 *                                                    → bbox 与查询框重叠，但几何不相交
 * </pre>
 * C 是验证"两级过滤"价值的关键用例：它证明 GIST 细筛真的剔除了
 * bbox 层面的假阳性。如果只建 bbox 索引、不做 {@code ST_Intersects}，
 * C 会被错误返回。
 *
 * <p>查询框固定为 (100,30)-(120,40)。
 *
 * <p>Docker 未启动时整个类被跳过，不阻塞 {@code mvn test}。
 *
 * <p>命名说明：项目只用 surefire（没有 failsafe），而 surefire 默认只认
 * {@code *Test / Test* / *Tests / *TestCase} 四种后缀，所以类名用
 * {@code IntegrationTest} 结尾，否则 {@code mvn test} 不会执行它。
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class AdminBoundaryMapperIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGIS =
            new PostgreSQLContainer<>(DockerImageName.parse("postgis/postgis:16-3.4")
                    .asCompatibleSubstituteFor("postgres"))
                    .withDatabaseName("polaris_test")
                    .withUsername("test")
                    .withPassword("test");

    /**
     * 注意：这里故意**不带** {@code currentSchema=polaris_weather}。
     * 生产库的 polaris_weather schema 是外部预建的，容器里没有；
     * 用默认 public schema 让 Liquibase 直接建表，测的还是同一份迁移脚本。
     */
    @DynamicPropertySource
    static void registerPgProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> POSTGIS.getJdbcUrl() + "?useSSL=false");
        registry.add("spring.datasource.username", POSTGIS::getUsername);
        registry.add("spring.datasource.password", POSTGIS::getPassword);
        registry.add("jwt.secret",
                () -> "admin-boundary-it-secret-must-be-at-least-32-bytes");
        registry.add("qweather.key", () -> "test-key-not-real");
        // 测试里不需要 GeoServer，探活失败会自动跳过，保持默认即可
    }

    @Autowired
    private AdminBoundaryMapper mapper;

    @Autowired
    private JdbcTemplate jdbc;

    private Long regionId;
    private Long insideId;
    private Long farAwayId;
    private Long donutId;

    @BeforeEach
    void seed() {
        // 外键要求先有 region；regions 只对 name / region_type 有 NOT NULL 约束
        jdbc.update("DELETE FROM admin_boundaries");
        jdbc.update("DELETE FROM regions");

        regionId = jdbc.queryForObject(
                "INSERT INTO regions(name, region_type) VALUES ('测试区域','administrative') RETURNING id",
                Long.class);

        insideId = insertBoundary("内部边界", "116", "39", "117", "40",
                "{\"type\":\"Polygon\",\"coordinates\":[[[116,39],[117,39],[117,40],[116,40],[116,39]]]}");

        farAwayId = insertBoundary("远处边界", "0", "0", "1", "1",
                "{\"type\":\"Polygon\",\"coordinates\":[[[0,0],[1,0],[1,1],[0,1],[0,0]]]}");

        // 甜甜圈：外环 95~125 / 25~45，内洞 99~121 / 29~41。
        // 查询框 (100,30)-(120,40) 完全落在洞里 → bbox 重叠但几何不相交
        donutId = insertBoundary("甜甜圈边界", "95", "25", "125", "45",
                "{\"type\":\"MultiPolygon\",\"coordinates\":[["
                        + "[[95,25],[125,25],[125,45],[95,45],[95,25]],"
                        + "[[99,29],[121,29],[121,41],[99,41],[99,29]]"
                        + "]]}");
    }

    private Long insertBoundary(String name, String minLon, String minLat,
                                String maxLon, String maxLat, String geojson) {
        AdminBoundary boundary = AdminBoundary.builder()
                .regionId(regionId)
                .name(name)
                .level("city")
                .minLon(new BigDecimal(minLon))
                .minLat(new BigDecimal(minLat))
                .maxLon(new BigDecimal(maxLon))
                .maxLat(new BigDecimal(maxLat))
                .featureCount(1)
                .build();
        mapper.insert(boundary);
        // geom 不映射实体，用专用 SQL 写入（与生产链路一致）
        mapper.updateGeom(boundary.getId(), geojson);
        return boundary.getId();
    }

    // ------------------------------------------------------------------
    // 1. 框选：两级过滤
    // ------------------------------------------------------------------

    @Test
    @DisplayName("框选：只返回真正相交的边界，bbox 相交但几何不相交的甜甜圈被剔除")
    void searchByBbox_should_filter_false_positive_by_geometry() {
        IPage<AdminBoundary> page = mapper.searchByBbox(
                new Page<>(1, 10), 100, 30, 120, 40);

        List<String> names = page.getRecords().stream().map(AdminBoundary::getName).sorted().toList();
        assertThat(names)
                .as("只应命中内部边界；远处边界 bbox 不重叠，甜甜圈几何不相交")
                .containsExactly("内部边界");
        assertThat(page.getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("框选：查询框完全落在甜甜圈洞外时能命中它（验证不是把甜甜圈永久排除）")
    void searchByBbox_should_hit_donut_when_box_crosses_its_ring() {
        // 查询框横跨外环左侧实体部分：x 96~98, y 32~34
        IPage<AdminBoundary> page = mapper.searchByBbox(
                new Page<>(1, 10), 96, 32, 98, 34);

        assertThat(page.getRecords()).extracting(AdminBoundary::getName)
                .contains("甜甜圈边界");
    }

    // ------------------------------------------------------------------
    // 2. 点包含（ST_Intersects 而非 ST_Contains）
    // ------------------------------------------------------------------

    @Test
    @DisplayName("点包含：内部点命中；边界线上的点也必须命中")
    void findByPoint_should_include_point_on_boundary_line() {
        List<AdminBoundary> inside = mapper.findByPoint(116.5, 39.5, null);
        assertThat(inside).extracting(AdminBoundary::getName).contains("内部边界");

        // (116, 39) 正好落在内部边界的左下角顶点上：
        // 用 ST_Contains 会漏，ST_Intersects 才能命中——这是本项目的铁律
        List<AdminBoundary> onEdge = mapper.findByPoint(116.0, 39.0, null);
        assertThat(onEdge).extracting(AdminBoundary::getName)
                .as("边界线上的点必须能查到（ST_Intersects 语义）")
                .contains("内部边界");
    }

    @Test
    @DisplayName("点包含：level 过滤生效")
    void findByPoint_should_respect_level_filter() {
        assertThat(mapper.findByPoint(116.5, 39.5, "province")).isEmpty();
        assertThat(mapper.findByPoint(116.5, 39.5, "city")).hasSize(1);
    }

    @Test
    @DisplayName("点包含：无命中时返回空列表而不是 null")
    void findByPoint_should_return_empty_list_when_no_hit() {
        assertThat(mapper.findByPoint(10.0, 10.0, null)).isEmpty();
    }

    // ------------------------------------------------------------------
    // 3. 面积 / 有效性 / 类型（一次查询）
    // ------------------------------------------------------------------

    @Test
    @DisplayName("面积：1°×1° 在 39.5°N 约 9.5e9 平方米（证明用了 ::geography）")
    void calculateArea_should_return_square_meters() {
        Double area = mapper.calculateArea(insideId);

        assertThat(area).isNotNull();
        // 若误用 ST_Area(geom)，结果会是 1.0（平方度），量级差 10 个数量级
        assertThat(area).isBetween(8.0E9, 1.1E10);
    }

    @Test
    @DisplayName("calculateAreaWithValidity：key 全小写，且几何有效")
    void calculateAreaWithValidity_should_expose_lowercase_keys() {
        Map<String, Object> row = mapper.calculateAreaWithValidity(insideId);

        assertThat(row).containsKeys("aream2", "valid", "reason", "geomtype");
        assertThat(row.get("valid")).isEqualTo(true);
        assertThat((String) row.get("geomtype")).isEqualTo("ST_MultiPolygon");
    }

    @Test
    @DisplayName("面积：不存在的 id 返回 null（Service 层需判空）")
    void calculateArea_should_return_null_for_unknown_id() {
        assertThat(mapper.calculateArea(-1L)).isNull();
    }

    // ------------------------------------------------------------------
    // 4. 索引存在性（守护 changeset admin:10 / admin:11）
    // ------------------------------------------------------------------

    @Test
    @DisplayName("changeset admin:10：bbox 四列复合 B-tree 索引存在且列顺序正确")
    void bbox_index_should_exist_with_four_columns() {
        String indexDef = jdbc.queryForObject(
                "SELECT indexdef FROM pg_indexes WHERE indexname = 'idx_admin_boundaries_bbox_4col'",
                String.class);

        assertThat(indexDef)
                .as("缺少该索引时，searchByBbox 的 bbox 粗筛会退化为全表扫描")
                .isNotNull()
                .contains("min_lon", "min_lat", "max_lon", "max_lat");
    }

    @Test
    @DisplayName("changeset admin:11：layer_key 索引是部分唯一索引（带 WHERE 谓词）")
    void layer_key_index_should_be_partial_unique() {
        Map<String, Object> row = jdbc.queryForMap("""
                SELECT i.indisunique,
                       i.indpred IS NOT NULL AS has_predicate
                FROM pg_index i
                JOIN pg_class c ON c.oid = i.indexrelid
                WHERE c.relname = 'uk_layer_metadata_layer_key_active'
                """);

        assertThat(row.get("indisunique")).as("必须是唯一索引").isEqualTo(true);
        assertThat(row.get("has_predicate"))
                .as("必须带 WHERE is_deleted = false 谓词，否则软删后同 key 无法重建")
                .isEqualTo(true);
    }
}
