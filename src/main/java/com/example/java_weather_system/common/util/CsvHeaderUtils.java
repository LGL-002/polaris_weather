package com.example.java_weather_system.common.util;

import java.util.Map;
import java.util.Set;

/**
 * CSV 表头工具类。
 *
 * <p><b>职责</b>：
 * <ul>
 *     <li>定义 CSV 列名到 {@code weather_data} 字段的别名映射</li>
 *     <li>定义系统支持的规范列名集合</li>
 *     <li>提供表头规范化方法</li>
 * </ul>
 *
 * <p><b>为什么抽成公共类？</b>
 * {@code CsvFileHandler}（表头校验）和 {@code WeatherCsvUploadServiceImpl}
 * （行级解析）都要用同一套映射。抽出来保证"校验的列"和"解析的列"完全一致。
 *
 * <p><b>覆盖范围</b>：{@code weather_data} 全部 19 个业务字段
 * （除 {@code id} / {@code created_at} / {@code data_source}）。
 */
public final class CsvHeaderUtils {

    private CsvHeaderUtils() {
    }

    /**
     * 列名别名映射：CSV 原始列名（小写） → 规范列名。
     *
     * <p>支持中文用户的常见别称（temp / rh / precip 等）。
     * <p>未映射的列会被忽略，不报错。
     */
    public static final Map<String, String> HEADER_ALIAS = Map.<String, String>ofEntries(
            // ---------- 标识 ----------
            Map.entry("region", "region_id"),
            Map.entry("regionid", "region_id"),
            Map.entry("region_id", "region_id"),
            Map.entry("区域", "region_id"),
            Map.entry("区域id", "region_id"),

            // ---------- 时间 ----------
            Map.entry("time", "observed_at"),
            Map.entry("datetime", "observed_at"),
            Map.entry("date", "observed_at"),
            Map.entry("observedat", "observed_at"),
            Map.entry("observed_at", "observed_at"),
            Map.entry("观测时间", "observed_at"),
            Map.entry("时间", "observed_at"),

            // ---------- 温度 / 湿度 ----------
            Map.entry("temp", "temperature"),
            Map.entry("temp_c", "temperature"),
            Map.entry("temperature", "temperature"),
            Map.entry("温度", "temperature"),
            Map.entry("rh", "humidity"),
            Map.entry("humidity_pct", "humidity"),
            Map.entry("humidity", "humidity"),
            Map.entry("湿度", "humidity"),

            // ---------- 风 ----------
            Map.entry("wind", "wind_speed"),
            Map.entry("windspeed", "wind_speed"),
            Map.entry("wind_speed", "wind_speed"),
            Map.entry("风速", "wind_speed"),
            Map.entry("winddir", "wind_direction"),
            Map.entry("wind_direction", "wind_direction"),
            Map.entry("风向", "wind_direction"),
            Map.entry("windscale", "wind_scale"),
            Map.entry("wind_scale", "wind_scale"),
            Map.entry("风力等级", "wind_scale"),
            Map.entry("windgust", "wind_gust"),
            Map.entry("wind_gust", "wind_gust"),
            Map.entry("阵风", "wind_gust"),

            // ---------- 降水 ----------
            Map.entry("precip", "precipitation"),
            Map.entry("rain", "precipitation"),
            Map.entry("precipitation", "precipitation"),
            Map.entry("降水", "precipitation"),
            Map.entry("precipintensity", "precip_intensity"),
            Map.entry("precip_intensity", "precip_intensity"),
            Map.entry("降水强度", "precip_intensity"),
            Map.entry("preciptype", "precip_type"),
            Map.entry("precip_type", "precip_type"),
            Map.entry("降水类型", "precip_type"),

            // ---------- 体感 / 露点 ----------
            Map.entry("feelslike", "feels_like"),
            Map.entry("feels_like", "feels_like"),
            Map.entry("体感温度", "feels_like"),
            Map.entry("dewpoint", "dew_point"),
            Map.entry("dew_point", "dew_point"),
            Map.entry("露点", "dew_point"),

            // ---------- 天气现象 ----------
            Map.entry("condition", "condition_text"),
            Map.entry("conditiontext", "condition_text"),
            Map.entry("condition_text", "condition_text"),
            Map.entry("天气", "condition_text"),
            Map.entry("天气现象", "condition_text"),
            Map.entry("conditioncode", "condition_code"),
            Map.entry("condition_code", "condition_code"),
            Map.entry("天气代码", "condition_code"),

            // ---------- 其他 ----------
            Map.entry("pressure", "pressure"),
            Map.entry("气压", "pressure"),
            Map.entry("visibility", "visibility"),
            Map.entry("能见度", "visibility"),
            Map.entry("cloudcover", "cloud_cover"),
            Map.entry("cloud_cover", "cloud_cover"),
            Map.entry("云量", "cloud_cover"),
            Map.entry("uvindex", "uv_index"),
            Map.entry("uv_index", "uv_index"),
            Map.entry("紫外线", "uv_index")
    );

    /**
     * 系统支持的全部规范列名（不含 {@code id} / {@code created_at} / {@code data_source}）。
     */
    public static final Set<String> SUPPORTED_COLUMNS = Set.of(
            "region_id", "observed_at",
            "temperature", "humidity",
            "wind_speed", "wind_direction", "wind_scale", "wind_gust",
            "precipitation", "precip_intensity", "precip_type",
            "feels_like", "dew_point",
            "condition_text", "condition_code",
            "pressure", "visibility", "cloud_cover", "uv_index"
    );

    /**
     * 规范化表头列名。
     *
     * @param rawName CSV 原始列名
     * @return 规范列名（如 "temp" → "temperature"）；未识别的返回小写原名
     */
    public static String normalize(String rawName) {
        if (rawName == null) return null;
        String lower = rawName.trim().toLowerCase();
        return HEADER_ALIAS.getOrDefault(lower, lower);
    }
}
