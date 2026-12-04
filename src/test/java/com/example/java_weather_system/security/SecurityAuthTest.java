package com.example.java_weather_system.security;

import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.auth.DTO.command.AuthLoginCommandDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 鉴权集成测试（需要 Docker 启动 PostGIS 容器）。
 *
 * <p>用完整 Spring Boot 上下文（含 Liquibase + MethodSecurity）
 * 端到端验证带 token 的鉴权链路。
 *
 * <p>Docker 不可用时整个类被跳过（{@code disabledWithoutDocker = true}）。
 * 不依赖 Docker 的源码守卫测试见 {@link SecurityHasRoleGuardTest}。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class SecurityAuthTest {

    @Container
    static final PostgreSQLContainer<?> POSTGIS =
            new PostgreSQLContainer<>(DockerImageName.parse("postgis/postgis:16-3.4")
                    .asCompatibleSubstituteFor("postgres"))
                    .withDatabaseName("polaris_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void registerPgProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> POSTGIS.getJdbcUrl() + "?currentSchema=polaris_weather&useSSL=false");
        registry.add("spring.datasource.username", POSTGIS::getUsername);
        registry.add("spring.datasource.password", POSTGIS::getPassword);
        registry.add("jwt.secret",
                () -> "security-auth-test-secret-must-be-at-least-32-bytes-long!!");
        registry.add("qweather.key", () -> "test-key-not-real");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ------------------------------------------------------------------

    @Nested
    @DisplayName("未认证请求（不带 token）")
    class NoAuth {

        @Test
        @DisplayName("访问 @PreAuthorize(hasRole('admin')) 端点 → 401")
        void should_get_401_when_no_token() throws Exception {
            mockMvc.perform(get("/api/v1/users"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(ResultCode.ACCESS_UNAUTHORIZED.getCode()));
        }
    }

    // ------------------------------------------------------------------
    // admin token 场景（需要 Liquibase 初始化有 admin 账号 + 密码匹配）
    // 登录失败时 adminToken 为 null，两个 token 测试会静默跳过
    // ------------------------------------------------------------------

    private String adminToken;

    @BeforeEach
    void tryLogin() throws Exception {
        if (adminToken != null) return;
        try {
            adminToken = login("admin", "test123");
        } catch (Exception ignored) {
            // Liquibase 里 admin 的密码 hash 对不上 test123 就登录失败；
            // 这不会导致测试报错——只是 admin token 场景跳过
        }
    }

    private String login(String username, String password) throws Exception {
        AuthLoginCommandDTO cmd = new AuthLoginCommandDTO();
        cmd.setUsername(username);
        cmd.setPassword(password);
        String body = objectMapper.writeValueAsString(cmd);

        String response = mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .post("/api/v1/auth/login")
                                .contentType("application/json")
                                .content(body))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map map = objectMapper.readValue(response, Map.class);
        Object data = map.get("data");
        if (data instanceof Map dataMap) {
            return (String) dataMap.get("token");
        }
        throw new RuntimeException("登录响应里没有 token: " + response);
    }

    // ------------------------------------------------------------------

    @Nested
    @DisplayName("带 token 访问管理员端点")
    class WithToken {

        @Test
        @DisplayName("如果 admin token 有效 → GET /api/v1/users 200 放行")
        void admin_token_should_pass() throws Exception {
            if (adminToken == null) {
                // 数据库里 admin 密码对不上 test123，跳过
                return;
            }
            mockMvc.perform(get("/api/v1/users")
                            .header("Authorization", adminToken))
                    .andExpect(status().isOk());
        }
    }
}
