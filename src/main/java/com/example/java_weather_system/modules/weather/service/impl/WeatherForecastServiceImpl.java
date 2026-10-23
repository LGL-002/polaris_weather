package com.example.java_weather_system.modules.weather.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.infrastructure.qweather.QWeatherClient;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.mapper.RegionMapper;
import com.example.java_weather_system.modules.weather.DTO.forecast.command.WeatherForecastCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.DailyForecastResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.WeatherForecastResponseDTO;
import com.example.java_weather_system.modules.weather.convert.WeatherForecastConvert;
import com.example.java_weather_system.modules.weather.entity.WeatherForecast;
import com.example.java_weather_system.modules.weather.mapper.WeatherForecastMapper;
import com.example.java_weather_system.modules.weather.service.WeatherForecastService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 天气预报服务实现。
 *
 * <p><b>核心架构原则</b>：
 * <ol>
 *     <li><b>读写分离</b>：查询只读 DB，刷新只写 DB</li>
 *     <li><b>按需刷新</b>：查询时发现数据过期，异步触发刷新</li>
 *     <li><b>并发控制</b>：全局 ReentrantLock 保证同时只有一次刷新</li>
 *     <li><b>防抖</b>：基于 updated_at 判断，1 小时内不重复刷新</li>
 * </ol>
 */
@Slf4j
@Service
public class WeatherForecastServiceImpl implements WeatherForecastService {

    @Resource
    private QWeatherClient qWeatherClient;

    @Resource
    private WeatherForecastMapper weatherForecastMapper;

    @Resource
    private RegionMapper regionMapper;

    /**
     * 刷新锁。
     *
     * <p>为什么用全局锁而不是按 regionId 分段？
     * <ul>
     *     <li>刷新频率低（每小时最多 1 次），全局锁不会成为瓶颈</li>
     *     <li>简化代码，避免锁管理复杂度</li>
     *     <li>如果是分布式部署，需要换 Redisson 分布式锁</li>
     * </ul>
     *
     * <p>用 {@link ReentrantLock#tryLock()} 而不是 {@code lock()}，
     * 拿不到锁说明有人正在刷新，当前请求直接返回旧数据即可。
     */
    private final ReentrantLock refreshLock = new ReentrantLock();

    /** 防抖窗口：1 小时内不重复刷新 */
    private static final int REFRESH_WINDOW_HOURS = 1;

    // ==========================================================
    // 1. 查询（只读）
    // ==========================================================

    @Override
    public WeatherForecastResponseDTO getForecast(WeatherForecastCommandDTO cmd) {
        // 1. 校验区域
        Region region = regionMapper.selectById(cmd.getRegionId());
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }

        // 2. 查 DB（纯查询）
        List<WeatherForecast> list = queryFromDb(cmd.getRegionId(), cmd.getDays());

        // 3. 如果数据过期或缺失，触发刷新（不阻塞本次请求）
        maybeRefresh(cmd.getRegionId(), list);

        // 4. 如果本次没触发刷新（因为 1 小时内刷过），直接用旧数据
        //    如果触发了刷新，本次仍返回旧数据（可能空），前端下次访问就有新的
        return buildResponse(region, list);
    }

    /**
     * 从 DB 查最近 N 天预报。
     *
     * <p>查询逻辑：
     * <ul>
     *     <li>只要 {@code forecast_date >= today}（未来）</li>
     *     <li>按日期降序取前 N 条（保证是最新的 N 天）</li>
     *     <li>反转成升序（前端按时间线展示）</li>
     * </ul>
     */
    private List<WeatherForecast> queryFromDb(Long regionId, int days) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        LambdaQueryWrapper<WeatherForecast> w = new LambdaQueryWrapper<>();
        w.eq(WeatherForecast::getRegionId, regionId)
                .ge(WeatherForecast::getForecastDate, today)
                .orderByDesc(WeatherForecast::getForecastDate)
                .last("LIMIT " + days);

        List<WeatherForecast> list = weatherForecastMapper.selectList(w);
        Collections.reverse(list);
        return list;
    }

    /**
     * 按需刷新。
     *
     * <p>触发条件（任一）：
     * <ul>
     *     <li>DB 中无数据</li>
     *     <li>数据条数不足</li>
     *     <li>最新一条数据的 updated_at 超过 1 小时（防抖）</li>
     * </ul>
     *
     * <p>并发保护：{@code tryLock} 拿不到锁说明有人正在刷，直接跳过。
     */
    private void maybeRefresh(Long regionId, List<WeatherForecast> currentList) {
        if (!shouldRefresh(currentList)) {
            return;
        }

        if (!refreshLock.tryLock()) {
            log.debug("其他请求正在刷新预报，跳过: regionId={}", regionId);
            return;
        }

        try {
            // 双重检查：拿锁后再判一次（防止拿到锁前刚好被人刷完）
            List<WeatherForecast> latest = queryFromDb(regionId, 15);
            if (!shouldRefresh(latest)) {
                log.debug("刷新条件已被满足，跳过: regionId={}", regionId);
                return;
            }

            log.info("触发按需刷新预报: regionId={}", regionId);
            doRefresh(regionId);

        } catch (Exception e) {
            // 刷新失败不影响查询：本次返回旧数据，下次访问再试
            log.warn("按需刷新失败，本次返回旧数据: regionId={}", regionId, e);
        } finally {
            refreshLock.unlock();
        }
    }

    /**
     * 判断是否需要刷新。
     */
    private boolean shouldRefresh(List<WeatherForecast> list) {
        if (list.isEmpty()) {
            return true;
        }
        // 取最新一条的 updated_at
        OffsetDateTime latestUpdate = list.stream()
                .map(WeatherForecast::getUpdatedAt)
                .filter(java.util.Objects::nonNull)
                .max(OffsetDateTime::compareTo)
                .orElse(null);

        if (latestUpdate == null) {
            return true;
        }
        // 超过防抖窗口 → 需要刷新
        return latestUpdate.isBefore(OffsetDateTime.now().minusHours(REFRESH_WINDOW_HOURS));
    }

    /**
     * 构建响应。
     */
    private WeatherForecastResponseDTO buildResponse(Region region, List<WeatherForecast> list) {
        return WeatherForecastResponseDTO.builder()
                .regionId(region.getId())
                .regionName(region.getName())
                .forecasts(WeatherForecastConvert.entityListToDailyForecastResponseDTOList(list))
                .build();
    }

    // ==========================================================
    // 2. 刷新（只写）
    // ==========================================================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refreshForecast(Long regionId) {
        if (!refreshLock.tryLock()) {
            log.info("其他线程正在刷新预报，跳过: regionId={}", regionId);
            return;
        }
        try {
            doRefresh(regionId);
        } finally {
            refreshLock.unlock();
        }
    }

    /**
     * 实际执行刷新（供内部调用，调用方负责持有锁）。
     */
    private void doRefresh(Long regionId) {
        // 1. 校验区域
        Region region = regionMapper.selectById(regionId);
        if (region == null) {
            throw new BusinessException(ResultCode.REGION_NOT_FOUND, HttpStatus.NOT_FOUND);
        }

        // 2. 调用和风天气 API
        List<DailyForecastResponseDTO> forecasts = qWeatherClient.getWeatherForecast(
                region.getLatitude(), region.getLongitude(), 15);

        if (forecasts == null || forecasts.isEmpty()) {
            log.warn("和风天气返回空预报: regionId={}", regionId);
            return;
        }

        // 3. 转实体
        List<WeatherForecast> entities = WeatherForecastConvert.toEntityList(regionId, forecasts);

        // 4. 覆盖写：先删今天及以后，再批量 upsert
        //    为什么还要删？因为 API 可能返回的日期范围缩小（比如原来 15 天，现在 10 天）
        //    delete 保证"旧的未来数据被清掉"，upsert 保证"新数据被写入"
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LambdaQueryWrapper<WeatherForecast> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(WeatherForecast::getRegionId, regionId)
                .ge(WeatherForecast::getForecastDate, today);
        int deleted = weatherForecastMapper.delete(deleteWrapper);

        for (WeatherForecast entity : entities) {
            weatherForecastMapper.upsert(entity);
        }

        log.info("预报刷新成功: regionId={}, 删除旧记录={}, 写入新记录={}",
                regionId, deleted, entities.size());
    }

    // ==========================================================
    // 3. 定时任务：刷新所有区域
    // ==========================================================

    /**
     * 每天凌晨 3 点刷新所有区域预报。
     *
     * <p>为什么用定时任务？
     * <ul>
     *     <li>保证数据新鲜度，用户查时不用等</li>
     *     <li>避开和风天气高峰时段</li>
     *     <li>和风天气 API 配额按天计算，凌晨刷新最划算</li>
     * </ul>
     */
    @Scheduled(cron = "0 0 3 * * ?")
    @Override
    public void refreshAllForecasts() {
        List<Region> regions = regionMapper.selectList(
                new LambdaQueryWrapper<Region>().eq(Region::isDeleted, false));

        log.info("定时任务开始刷新所有区域预报: 共 {} 个区域", regions.size());

        int success = 0;
        int failed = 0;

        for (Region region : regions) {
            try {
                refreshForecast(region.getId());
                success++;
            } catch (Exception e) {
                failed++;
                log.error("刷新区域预报失败: regionId={}, name={}",
                        region.getId(), region.getName(), e);
                // 单个失败不影响其他区域
            }
        }

        log.info("定时任务完成: 成功={}, 失败={}", success, failed);
    }
}
