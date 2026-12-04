package com.example.java_weather_system.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.ClassUtils;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 源码守卫测试（纯单元测试，不需要 Docker / PostGIS / Spring Boot 应用上下文）。
 *
 * <p>职责：扫描项目里所有带 {@link PreAuthorize} 注解的 Controller 方法，
 * 检查 {@code hasRole('xxx')} 的写法是否正确——**不能多叠一层 ROLE_ 前缀**。
 *
 * <p>为什么需要这个测试：Spring Security 的 {@code hasRole('admin')}
 * 会自动把 role 转成 {@code ROLE_admin} 再去匹配 authority。
 * 如果有人不小心写成 {@code hasRole('ROLE_admin')}，
 * Security 会再叠一层变成 {@code ROLE_ROLE_admin}，永远匹配不上，
 * 导致管理员接口对所有人都 403（这就是 #003 修的 P0 bug）。
 *
 * <p>本测试用 Spring 的 {@link ClassPathScanningCandidateComponentProvider}
 * 扫描 classpath 里所有带 {@link RestController} 的 bean，
 * 然后用 Java reflection 读它们的 {@link PreAuthorize} 注解字符串。
 * 全程只在 class 文件层面工作，不启动任何 Spring 容器，**零启动成本**。
 *
 * <p>只要 Maven / Gradle 能跑，这个测试就一定能跑。
 */
class SecurityHasRoleGuardTest {

    private static final String BASE_PACKAGE = "com.example.java_weather_system";

    @Test
    @DisplayName("UserController 的 @PreAuthorize(hasRole('admin')) 不带 ROLE_ 前缀")
    void userController_hasRole_without_ROLE_prefix() throws Exception {
        Class<?> userController = Class.forName(
                "com.example.java_weather_system.modules.user.controller.UserController");
        Method[] methods = userController.getDeclaredMethods();

        boolean foundHasRole = false;
        for (Method m : methods) {
            PreAuthorize pa = m.getAnnotation(PreAuthorize.class);
            if (pa == null) continue;
            String expr = pa.value();
            if (expr.contains("hasRole")) {
                assertFalse(
                        expr.contains("ROLE_"),
                        String.format(
                                "❌ %s.%s 的 @PreAuthorize 表达式包含 ROLE_ 前缀：%s\n"
                                        + "hasRole 会自动加 ROLE_，再写一层会变成 ROLE_ROLE_admin，永远匹配不上。",
                                userController.getSimpleName(), m.getName(), expr));
                foundHasRole = true;
            }
        }
        assertTrue(foundHasRole, "UserController 上应该至少有一个带 hasRole 的 @PreAuthorize 方法");
    }

    @Test
    @DisplayName("全项目扫描：没有 hasRole('ROLE_xxx') 的错误写法")
    void all_controllers_no_ROLE_prefix_in_hasRole() throws Exception {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));

        List<String> violations = new ArrayList<>();

        for (var beanDef : scanner.findCandidateComponents(BASE_PACKAGE)) {
            Class<?> clazz = ClassUtils.forName(beanDef.getBeanClassName(),
                    getClass().getClassLoader());
            for (Method m : clazz.getDeclaredMethods()) {
                PreAuthorize pa = m.getAnnotation(PreAuthorize.class);
                if (pa == null) continue;
                String expr = pa.value();
                // hasRole('ROLE_admin') / hasRole("ROLE_admin") —— 多叠了一层 ROLE_
                if (expr.matches("(?s).*hasRole\\(['\"]ROLE_.*")) {
                    violations.add(String.format(
                            "  %s.%s → %s",
                            clazz.getSimpleName(), m.getName(), expr));
                }
            }
        }

        assertTrue(
                violations.isEmpty(),
                "❌ 发现 " + violations.size() + " 处 hasRole 写错（多叠了 ROLE_ 前缀）：\n"
                        + String.join("\n", violations) + "\n\n"
                        + "正确写法：hasRole('admin')；错误写法：hasRole('ROLE_admin')。\n"
                        + "原因：Spring Security 的 hasRole 会自动加 ROLE_ 前缀再匹配。");
    }
}
