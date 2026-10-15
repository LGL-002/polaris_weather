package com.example.java_weather_system.common.enums;

/**
 * 上传冲突处理模式。
 */
public enum UploadMode {

    /**
     * 同区域已有边界时拒绝本次上传。
     *
     * <p>默认行为。适合防止误操作覆盖。
     */
    REJECT,

    /**
     * 同区域已有边界时替换旧边界。
     *
     * <p>替换时保持原记录 id 不变，只更新字段。
     */
    REPLACE
}
