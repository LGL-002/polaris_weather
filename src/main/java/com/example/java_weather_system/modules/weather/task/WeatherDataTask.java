package com.example.java_weather_system.modules.weather.task;

import com.example.java_weather_system.modules.weather.service.WeatherDataService;
import com.example.java_weather_system.modules.alert.task.AlertRecordsTask;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WeatherDataTask {
    @Resource
    private WeatherDataService weatherDataService;
    @Resource
    private AlertRecordsTask alertRecordsTask;

//    /**
//     * 项目启动后立即执行一次
//     */
//    @PostConstruct
//    public void init() {
//        // 使用新线程异步执行，不阻塞应用启动
//        new Thread(() -> {
//            try {
//                // 等待几秒，确保数据库连接等资源完全就绪
//                Thread.sleep(3000);
//                log.info("===== 启动后立即执行首次拉取 =====");
//                weatherDataService.saveAllCurrentWeather();
//                alertRecordsTask.detectAlert();
//            } catch (Exception e) {
//                log.error("启动后首次拉取失败: {}", e.getMessage(), e);
//            }
//        }).start();
//    }


    /**
     * 定时任务：每小时整点拉取所有区域的实时天气，拉取完成后立即检测预警
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void fetchAllCurrentWeather() {
        log.info("===== 开始执行定时任务：拉取实时天气 =====");
        long start = System.currentTimeMillis();
        try {
            // 1. 拉取并保存天气数据
            weatherDataService.saveAllCurrentWeather();
            log.info("===== 天气数据拉取完成，耗时: {}ms =====", System.currentTimeMillis() - start);

            // 2. 数据拉取成功后，立即触发预警检测
            log.info("===== 开始执行预警检测（天气数据拉取后触发） =====");
            alertRecordsTask.detectAlert();

        } catch (Exception e) {
            log.error("定时任务执行失败: {}", e.getMessage(), e);
        }
        log.info("===== 整体定时任务完成，总耗时: {}ms =====", System.currentTimeMillis() - start);
    }
}
