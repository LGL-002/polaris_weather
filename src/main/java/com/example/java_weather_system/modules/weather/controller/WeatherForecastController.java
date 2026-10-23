package com.example.java_weather_system.modules.weather.controller;

import com.example.java_weather_system.modules.weather.DTO.forecast.command.WeatherForecastCommandDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.WeatherForecastResponseDTO;
import com.example.java_weather_system.common.response.Result;
import com.example.java_weather_system.modules.weather.service.WeatherForecastService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 天气预报接口。
 *
 * <p><b>读写分离设计</b>：
 * <ul>
 *     <li>GET /forecast — 只读 DB，不触发外部 API</li>
 *     <li>POST /refresh — 管理员手动刷新单个区域</li>
 *     <li>POST /refresh-all — 管理员全量刷新</li>
 * </ul>
 */
@RestController
@RequestMapping("/weather-forecast")
public class WeatherForecastController {
    @Resource
    private WeatherForecastService weatherForecastService;

    /**
     * 查询天气预报。
     *
     * <p><b>为什么从 POST 改成 GET？</b>
     * <ul>
     *     <li>这是查询操作，没有副作用（改造后不再触发刷新）</li>
     *     <li>GET 语义清晰，浏览器可缓存</li>
     *     <li>符合 RESTful 规范</li>
     * </ul>
     *
     * <p><b>首次访问无数据怎么办？</b>
     * 后端会检测数据缺失，**异步**触发刷新（不阻塞本次请求）。
     * 本次返回空列表，前端可以提示"数据加载中，请稍后刷新"。
     * 第二次访问就有数据了。
     */
    @GetMapping("/forecast")
    public Result<WeatherForecastResponseDTO> getForecast(
            @Valid @ModelAttribute WeatherForecastCommandDTO commandDTO) {
        return Result.success(weatherForecastService.getForecast(commandDTO));
    }

    /**
     * 手动刷新单个区域的预报。
     *
     * <p>限管理员使用。用于：
     * <ul>
     *     <li>首次部署后立即填充数据</li>
     *     <li>发现数据异常时手动修复</li>
     *     <li>定时任务失败后补跑</li>
     * </ul>
     */
    @PostMapping("/refresh")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> refresh(@RequestParam Long regionId) {
        weatherForecastService.refreshForecast(regionId);
        return Result.success();
    }

    /**
     * 手动刷新所有区域的预报。
     *
     * <p>限管理员使用。批量操作，耗时较长。
     */
    @PostMapping("/refresh-all")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> refreshAll() {
        weatherForecastService.refreshAllForecasts();
        return Result.success();
    }
}
