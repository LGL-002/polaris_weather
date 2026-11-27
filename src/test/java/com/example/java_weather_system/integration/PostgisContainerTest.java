package com.example.java_weather_system.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * PostGIS 集成测试的“地基”测试。
 *
 * <p>作用有两个：
 * 1. 证明本机 Docker 能拉起 PostGIS 容器（这是后面所有 Mapper 集成测试的前提）；
 * 2. 用一条真实 SQL 验证一个最容易踩的坑：面积必须用 {@code ::geography}，
 *    否则 {@code ST_Area(geom)} 返回的是“平方度”，数值再大也没有物理意义。
 *
 * <p>Docker 未启动时整个类会被跳过（{@code disabledWithoutDocker}），不会阻塞 {@code mvn test}。
 * 后续真实的 Mapper 集成测试，照这个类复制容器定义即可。
 */
@Testcontainers(disabledWithoutDocker = true)
class PostgisContainerTest {

    @Container
    static final PostgreSQLContainer<?> POSTGIS =
            new PostgreSQLContainer<>(DockerImageName.parse("postgis/postgis:16-3.4")
                    // 非官方 postgres 镜像需显式声明兼容，否则 Testcontainers 拒绝启动
                    .asCompatibleSubstituteFor("postgres"))
                    .withDatabaseName("polaris_test")
                    .withUsername("test")
                    .withPassword("test");

    @Test
    @DisplayName("容器内的 PostGIS 可用，且 geography 面积返回平方米")
    void postgis_should_be_available_and_compute_geography_area() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                POSTGIS.getJdbcUrl(), POSTGIS.getUsername(), POSTGIS.getPassword());
             Statement st = conn.createStatement()) {

            st.execute("CREATE EXTENSION IF NOT EXISTS postgis");

            try (ResultSet rs = st.executeQuery(
                    "SELECT ST_Area(ST_GeomFromText('POLYGON((0 0,0 1,1 1,1 0,0 0))', 4326)::geography)")) {
                assertThat(rs.next()).isTrue();
                // 赤道附近 1°×1° 约 1.2e10 平方米；若误用 ST_Area(geom) 只会得到 1.0
                assertThat(rs.getDouble(1)).isGreaterThan(1.0E10);
            }
        }
    }
}
