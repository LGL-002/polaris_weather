package com.example.java_weather_system.security;

import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.modules.auth.DTO.command.AuthLoginCommandDTO;
import com.example.java_weather_system.modules.user.entity.User;
import com.example.java_weather_system.modules.user.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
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

    @Autowired
    private UserMapper userMapper;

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
    // admin token 场景
    // Liquibase 种入的 admin 密码哈希是占位串（非 BCrypt），直接用 test123 登录必然 400。
    // 这里在测试库把密码改写成 test123 的真实 BCrypt 哈希，让「带 token 访问」链路
    // 得到真实验证；只影响容器内的临时库，不涉及任何生产数据。
    // ------------------------------------------------------------------

    private String adminToken;

    @BeforeEach
    void tryLogin() throws Exception {
        if (adminToken != null) return;

        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getUsername, "admin")
                .set(User::getPasswordHash, new BCryptPasswordEncoder().encode("test123")));

        adminToken = login("admin", "test123");
    }

    private String login(String username, String password) throws Exception {
        AuthLoginCommandDTO cmd = new AuthLoginCommandDTO();
        cmd.setUsername(username);
        cmd.setPassword(password);
        String body = objectMapper.writeValueAsString(cmd);

        MockHttpServletResponse response = mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .post("/api/v1/auth/login")
                                .contentType("application/json")
                                .content(body))
                .andReturn()
                .getResponse();

        // 不用 andExpect：登录失败时要能抛出可读异常，而不是 AssertionError
        if (response.getStatus() != 200) {
            throw new IllegalStateException("登录失败: HTTP " + response.getStatus()
                    + " body=" + response.getContentAsString());
        }

        String content = response.getContentAsString();
        Map map = objectMapper.readValue(content, Map.class);
        Object data = map.get("data");
        if (data instanceof Map dataMap) {
            return (String) dataMap.get("token");
        }
        throw new IllegalStateException("登录响应里没有 token: " + content);
    }

    // ------------------------------------------------------------------

    @Nested
    @DisplayName("带 token 访问管理员端点")
    class WithToken {

        @Test
        @DisplayName("admin token 有效 → GET /api/v1/users 200 放行")
        void admin_token_should_pass() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .header("Authorization", adminToken))
                    .andExpect(status().isOk());
        }
    }
}
