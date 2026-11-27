package com.example.java_weather_system;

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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 应用上下文冒烟测试（容器版）。
 *
 * <p>原来的版本依赖开发者本机真实数据库和 PGSQL/JWT_SECRET 环境变量，换台机器必红；
 * 这里改成 Testcontainers 起一个真实的 PostGIS，由 Liquibase 建表后再加载 Spring 上下文。
 * 一次运行同时验证：数据源、Liquibase 迁移脚本、MyBatis-Plus、安全链路都能装配起来。
 *
 * <p>Docker 未启动时整类跳过，不阻塞 {@code mvn test}。
 * 注意：容器里的库使用默认 public schema（不拼 currentSchema），
 * 迁移脚本本身不带 schema 前缀，因此建表与实体查询都在同一 schema 内闭合。
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class JavaWeatherSystemApplicationTests {

    @Container
    static final PostgreSQLContainer<?> POSTGIS =
            new PostgreSQLContainer<>(DockerImageName.parse("postgis/postgis:16-3.4")
                    // postgis 镜像不是官方 postgres 镜像，必须显式声明兼容，否则容器启动前就会被拒绝
                    .asCompatibleSubstituteFor("postgres"))
                    .withDatabaseName("polaris_test")
                    .withUsername("test")
                    .withPassword("test");

    /**
     * 覆盖配置：数据源指向容器；同时补上仓库里没有默认值的环境变量占位符，
     * 否则上下文启动时解析 ${JWT_SECRET} / ${QW} 会直接失败。
     */
    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGIS::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGIS::getUsername);
        registry.add("spring.datasource.password", POSTGIS::getPassword);

        registry.add("jwt.secret", () -> "test-only-jwt-secret-should-be-at-least-32-bytes");
        registry.add("qweather.key", () -> "test-only-qweather-key");
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("上下文能启动，且 Liquibase 迁移后的库里 PostGIS 可用")
    void contextLoads() {
        // 能拿到 JdbcTemplate 说明数据源 + MyBatis-Plus + 迁移脚本都装配成功
        String postgisVersion = jdbcTemplate.queryForObject("SELECT PostGIS_Version()", String.class);
        assertThat(postgisVersion).isNotBlank();
    }
}
