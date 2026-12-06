package com.example.java_weather_system.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 预警模块可调参数。
 *
 * <p>放在根 config 包（项目约定新配置类统一位置），前缀 app.alert，
 * 对应 application.yaml 中的 app.alert 段。
 *
 * <p>为什么做成配置而不是硬编码：超时阈值属于运营策略，不同地区、
 * 不同季节对「僵尸预警」的容忍度不同，改 yaml 即可调整，无需改代码重新发版。
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.alert")
public class AlertProperties {

    /**
     * 待处理预警的超时小时数。
     *
     * <p>PENDING 记录的 created_at 超过该时长仍未处理，由半点清理任务
     * 静默置为 EXPIRED，防止区域断数据时预警永久挂起。默认 48 小时。
     */
    private Integer expireHours = 48;
}
