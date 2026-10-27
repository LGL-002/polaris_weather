package com.example.java_weather_system.modules.weather.service.impl;

import com.example.java_weather_system.modules.weather.entity.WeatherData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

/**
 * 天气数据批量插入器。
 *
 * <p><b>为什么用 JdbcTemplate 而不是 MyBatis-Plus saveBatch？</b>
 * <ul>
 *     <li>saveBatch 不支持 {@code ON CONFLICT DO NOTHING}</li>
 *     <li>我们需要精确统计"插入数 vs 跳过数"</li>
 *     <li>JdbcTemplate.batchUpdate 返回每行影响行数（冲突为 0，成功为 1）</li>
 * </ul>
 *
 * <p><b>字段覆盖</b>：{@code weather_data} 全部 19 个业务字段 + {@code data_source}。
 * 未在 CSV 中出现的字段传入 null（语义："该数据源未提供"）。
 *
 * <p><b>幂等</b>：依赖 {@code uk_weather_data_region_time} 唯一索引，
 * 冲突行静默跳过。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WeatherDataBatchInserter {

    private static final String UPSERT_SQL = """
        INSERT INTO weather_data (
            region_id, observed_at,
            temperature, humidity, wind_speed, wind_direction, wind_scale, wind_gust,
            precipitation, precip_intensity, precip_type,
            feels_like, dew_point,
            condition_text, condition_code,
            pressure, visibility, cloud_cover, uv_index,
            data_source
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT (region_id, observed_at) DO NOTHING
    """;

    private final JdbcTemplate jdbcTemplate;

    /**
     * 批量插入一批数据。
     *
     * @param batch  数据列表（建议 500~1000 条）
     * @param source 数据来源标记（如 "CSV"）
     * @return 实际插入行数（不含被跳过的冲突行）
     */
    public int insertBatch(List<WeatherData> batch, String source) {
        if (batch == null || batch.isEmpty()) return 0;

        int[] rows = jdbcTemplate.batchUpdate(UPSERT_SQL, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                WeatherData d = batch.get(i);
                int p = 1;
                ps.setLong(p++, d.getRegionId());
                ps.setObject(p++, d.getObservedAt());
                ps.setObject(p++, d.getTemperature());
                ps.setObject(p++, d.getHumidity());
                ps.setObject(p++, d.getWindSpeed());
                ps.setString(p++, d.getWindDirection());
                ps.setObject(p++, d.getWindScale());
                ps.setObject(p++, d.getWindGust());
                ps.setObject(p++, d.getPrecipitation());
                ps.setObject(p++, d.getPrecipIntensity());
                ps.setString(p++, d.getPrecipType());
                ps.setObject(p++, d.getFeelsLike());
                ps.setObject(p++, d.getDewPoint());
                ps.setString(p++, d.getConditionText());
                ps.setString(p++, d.getConditionCode());
                ps.setObject(p++, d.getPressure());
                ps.setObject(p++, d.getVisibility());
                ps.setObject(p++, d.getCloudCover());
                ps.setObject(p++, d.getUvIndex());
                ps.setString(p, source);
            }

            @Override
            public int getBatchSize() {
                return batch.size();
            }
        });

        int inserted = 0;
        for (int r : rows) if (r > 0) inserted++;

        log.debug("批量插入: 批大小={}, 实际插入={}", batch.size(), inserted);
        return inserted;
    }
}
