package com.example.java_weather_system.infrastructure.geoserver;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 应用启动时初始化 GeoServer。
 *
 * <p>流程：
 * <ol>
 *     <li>ping 探活：连不上就跳过，不影响应用启动</li>
 *     <li>确保 workspace 存在</li>
 *     <li>打印当前图层列表（便于排查）</li>
 * </ol>
 *
 * <p>为什么用 {@link ApplicationRunner} 而不是 {@code @PostConstruct}？
 * <ul>
 *     <li>ApplicationRunner 在 Spring 上下文完全就绪后执行，可以拿到完整 Bean</li>
 *     <li>@PostConstruct 时机太早，可能拿不到依赖</li>
 *     <li>ApplicationRunner 抛异常不影响应用启动（我们主动 try-catch）</li>
 * </ul>
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class GeoServerInitializer implements ApplicationRunner {

    private final GeoServerConfig config;
    private final GeoServerClient geoServerClient;

    @Override
    public void run(ApplicationArguments args) {
        if (!config.isAutoInit()) {
            log.info("GeoServer 自动初始化已关闭（app.geoserver.auto-init=false）");
            return;
        }

        log.info("========== 开始初始化 GeoServer ==========");

        // 1. 探活
        if (!geoServerClient.ping()) {
            log.warn("GeoServer 未启动或不可达，跳过初始化。业务不受影响。");
            return;
        }

        try {
            // 2. 确保 workspace
            geoServerClient.ensureWorkspace(config.getWorkspace());

            // 3. 打印图层（便于排查）
            var layers = geoServerClient.listLayerNames(config.getWorkspace());
            log.info("Workspace [{}] 下现有 {} 个图层: {}",
                    config.getWorkspace(), layers.size(), layers);

            log.info("========== GeoServer 初始化完成 ==========");
        } catch (Exception e) {
            // 初始化失败不影响应用启动，只记日志
            log.error("GeoServer 初始化失败（不影响应用启动）", e);
        }
    }
}
