package com.example.java_weather_system.modules.boundary.enumClass;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * PostGIS 几何有效性校验结果枚举。
 *
 * <p>ST_IsValidReason 的输出格式固定（见 <a href="https://postgis.net/docs/ST_IsValidReason.html">PostGIS 文档</a>），
 * 用枚举统一映射中文提示。
 *
 * <p>新增错误类型只需加一个枚举项，Service 层零改动。
 *
 * <p>匹配规则：startsWith 前缀匹配。
 * 例：{@code "Self-intersection[116.4 39.9]"} 命中关键字 {@code "Self-intersection"}。
 */
@Getter
@RequiredArgsConstructor
public enum GeometryValidityReason {

    /** 有效几何（PostGIS 固定返回 "Valid Geometry"） */
    VALID("Valid Geometry", "几何有效", true),

    /** 环自相交（比 Self-intersection 更具体，须放前面） */
    RING_SELF_INTERSECTION("Ring Self-intersection",
            "环自相交，请检查坐标是否有交叉", false),

    /** 多边形自相交 */
    SELF_INTERSECTION("Self-intersection",
            "多边形自相交，请用 QGIS 的『修复几何』工具处理", false),

    /** 内环跑到外环外面 */
    HOLE_OUTSIDE_SHELL("Hole lies outside shell",
            "内环跑到外环外面，请检查洞的位置", false),

    /** 洞中有洞 */
    NESTED_HOLES("Nested holes",
            "洞中有洞，GeoJSON 不支持嵌套洞", false),

    /** 环未闭合 */
    NOT_CLOSED("Ring is not closed",
            "环未闭合，首尾坐标必须相同", false),

    /** 坐标点太少 */
    TOO_FEW_POINTS("Too few points",
            "坐标点太少，多边形至少需要 4 个点（含闭合点）", false),

    /** 兜底：未能识别的错误 */
    UNKNOWN(null, "几何无效（原因未知）", false);

    /** PostGIS 原始输出的关键字；null 表示不参与匹配 */
    private final String keyword;

    /** 中文友好提示 */
    private final String message;

    /** 是否有效几何 */
    private final boolean valid;

    /**
     * 根据 PostGIS 的 {@code ST_IsValidReason} 输出匹配枚举。
     *
     * @param reason PostGIS 原始输出，如 {@code "Self-intersection[116.4 39.9]"}
     * @return 匹配的枚举项，未命中返回 {@link #UNKNOWN}
     */
    public static GeometryValidityReason fromReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return UNKNOWN;
        }
        for (GeometryValidityReason r : values()) {
            if (r.keyword != null && reason.startsWith(r.keyword)) {
                return r;
            }
        }
        return UNKNOWN;
    }
}
