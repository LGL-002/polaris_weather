package com.example.java_weather_system.modules.boundary.enumClass;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GeometryValidityReason 单元测试。
 *
 * <p>这是"纯单元测试"的模板：不启动 Spring、不连数据库，毫秒级完成。
 * 它锁住的是 {@link GeometryValidityReason#fromReason(String)} 的前缀匹配顺序——
 * 一旦有人把 RING_SELF_INTERSECTION 挪到 SELF_INTERSECTION 后面，这里立刻变红。
 */
class GeometryValidityReasonTest {

    @ParameterizedTest(name = "[{index}] \"{0}\" -> {1}")
    @CsvSource({
            "Valid Geometry, VALID",
            "Self-intersection[116.4 39.9], SELF_INTERSECTION",
            "Ring Self-intersection[116.4 39.9], RING_SELF_INTERSECTION",
            "Hole lies outside shell, HOLE_OUTSIDE_SHELL",
            "Nested holes, NESTED_HOLES",
            "Ring is not closed, NOT_CLOSED",
            "Too few points in geometry component, TOO_FEW_POINTS"
    })
    @DisplayName("PostGIS ST_IsValidReason 前缀应映射到对应枚举")
    void should_map_reason_prefix_to_enum(String reason, String expected) {
        assertThat(GeometryValidityReason.fromReason(reason))
                .isEqualTo(GeometryValidityReason.valueOf(expected));
    }

    @Test
    @DisplayName("环自相交优先于多边形自相交：前者更具体，必须排在前面")
    void should_prefer_ring_self_intersection_over_self_intersection() {
        assertThat(GeometryValidityReason.fromReason("Ring Self-intersection[0 0]"))
                .isEqualTo(GeometryValidityReason.RING_SELF_INTERSECTION);
    }

    @Test
    @DisplayName("null 与空白输入都归入 UNKNOWN，不能抛异常")
    void should_return_unknown_for_null_or_blank() {
        assertThat(GeometryValidityReason.fromReason(null)).isEqualTo(GeometryValidityReason.UNKNOWN);
        assertThat(GeometryValidityReason.fromReason("   ")).isEqualTo(GeometryValidityReason.UNKNOWN);
    }

    @Test
    @DisplayName("无法识别的 PostGIS 输出走 UNKNOWN 兜底")
    void should_return_unknown_for_unrecognized_reason() {
        assertThat(GeometryValidityReason.fromReason("some new postgis error"))
                .isEqualTo(GeometryValidityReason.UNKNOWN);
    }
}
