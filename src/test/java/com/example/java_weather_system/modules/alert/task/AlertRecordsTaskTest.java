package com.example.java_weather_system.modules.alert.task;

import com.example.java_weather_system.config.AlertProperties;
import com.example.java_weather_system.modules.alert.entity.AlertRecords;
import com.example.java_weather_system.modules.alert.entity.AlertRule;
import com.example.java_weather_system.modules.alert.enumClass.AlertStatus;
import com.example.java_weather_system.modules.alert.service.AlertEvaluator;
import com.example.java_weather_system.modules.alert.service.AlertRecordsService;
import com.example.java_weather_system.modules.alert.service.AlertRuleService;
import com.example.java_weather_system.modules.notification.service.AlertNotificationService;
import com.example.java_weather_system.modules.region.entity.Region;
import com.example.java_weather_system.modules.region.service.RegionService;
import com.example.java_weather_system.modules.weather.entity.WeatherData;
import com.example.java_weather_system.modules.weather.service.WeatherDataService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link AlertRecordsTask} 单元测试。
 *
 * <p>覆盖历史上容易炸的场景：
 * <ol>
 *     <li><b>空值</b>：气象字段（温度/降水/风速）允许为空，旧实现直接
 *         {@code .doubleValue()} 会抛 NPE，把调度线程打断；</li>
 *     <li><b>重复告警</b>：持续超阈值时每小时生成一条，待处理记录关闭前会刷屏；</li>
 *     <li><b>异常兜底</b>：任务内部任何异常都不能抛给调度框架；</li>
 *     <li><b>通知旁路</b>：预警产生后必须广播，且广播失败不影响预警主链路。</li>
 * </ol>
 *
 * <p>纯 Mockito 单元测试，不依赖数据库 / Docker，{@code mvn test} 一定跑得起来。
 * AlertEvaluator 是无状态纯逻辑，用 Spy 包真实对象，避免重复造一套阈值 mock。
 */
@ExtendWith(MockitoExtension.class)
class AlertRecordsTaskTest {

    @Mock
    private AlertRecordsService alertRecordsService;
    @Mock
    private AlertRuleService alertRuleService;
    @Mock
    private RegionService regionService;
    @Mock
    private WeatherDataService weatherDataService;
    @Mock
    private AlertNotificationService alertNotificationService;
    @Spy
    private AlertEvaluator alertEvaluator = new AlertEvaluator();
    @Spy
    private AlertProperties alertProperties = new AlertProperties();

    @InjectMocks
    private AlertRecordsTask task;

    private static final Long REGION_ID = 1L;
    private static final Long RULE_ID = 10L;

    // ------------------------------------------------------------------
    // 测试夹具
    // ------------------------------------------------------------------

    private AlertRule temperatureRule(String operator, String threshold) {
        return AlertRule.builder()
                .id(RULE_ID)
                .ruleName("高温预警")
                .dataType("temperature")
                .operator(operator)
                .threshold(threshold == null ? null : new BigDecimal(threshold))
                .alertLevel("红色")
                .isActive(true)
                .build();
    }

    private Region region() {
        return Region.builder().id(REGION_ID).name("测试区域").regionType("administrative").build();
    }

    private WeatherData weatherData(BigDecimal temperature) {
        return WeatherData.builder().id(100L).regionId(REGION_ID).temperature(temperature).build();
    }

    /** 把规则、区域、最新数据都塞好，让任务能走到"比较阈值"那一步 */
    private void givenSingleRegionWithData(AlertRule rule, WeatherData data) {
        when(alertRuleService.listActiveRules()).thenReturn(List.of(rule));
        when(regionService.list()).thenReturn(List.of(region()));
        when(weatherDataService.getLatestWeatherData(REGION_ID)).thenReturn(data);
    }

    // ------------------------------------------------------------------
    // 1. 空值保护
    // ------------------------------------------------------------------

    @Test
    @DisplayName("温度为 null 时跳过该区域，不抛 NPE、不生成记录")
    void should_skip_when_temperature_is_null() {
        givenSingleRegionWithData(temperatureRule(">", "35"), weatherData(null));

        assertThatCode(() -> task.detectAlert()).doesNotThrowAnyException();

        verify(alertRecordsService, never()).save(any());
    }

    @Test
    @DisplayName("降水为 null 时同样跳过（不同 dataType 走同样判空逻辑）")
    void should_skip_when_precipitation_is_null() {
        AlertRule rule = AlertRule.builder()
                .id(RULE_ID).ruleName("暴雨预警").dataType("precipitation")
                .operator(">").threshold(new BigDecimal("50")).build();
        WeatherData data = WeatherData.builder().id(100L).regionId(REGION_ID)
                .temperature(new BigDecimal("20")).precipitation(null).build();
        givenSingleRegionWithData(rule, data);

        assertThatCode(() -> task.detectAlert()).doesNotThrowAnyException();

        verify(alertRecordsService, never()).save(any());
    }

    @Test
    @DisplayName("阈值为 null 时跳过整条规则（脏规则不应中断整个任务）")
    void should_skip_rule_when_threshold_is_null() {
        AlertRule rule = temperatureRule(">", null);
        when(alertRuleService.listActiveRules()).thenReturn(List.of(rule));

        assertThatCode(() -> task.detectAlert()).doesNotThrowAnyException();

        verify(alertRecordsService, never()).save(any());
        // 阈值缺失时连区域都不该查，提前 continue
        verify(weatherDataService, never()).getLatestWeatherData(any());
    }

    @Test
    @DisplayName("未知 dataType 返回 null，跳过")
    void should_skip_when_data_type_unknown() {
        AlertRule rule = AlertRule.builder()
                .id(RULE_ID).ruleName("湿度规则").dataType("humidity")
                .operator(">").threshold(new BigDecimal("90")).build();
        givenSingleRegionWithData(rule, weatherData(new BigDecimal("20")));

        task.detectAlert();

        verify(alertRecordsService, never()).save(any());
    }

    // ------------------------------------------------------------------
    // 2. 重复告警去重（四态状态机下按 PENDING 去重）
    // ------------------------------------------------------------------

    @Test
    @DisplayName("同区域同规则已有 PENDING 记录 → 不重复生成")
    void should_not_duplicate_when_pending_exists() {
        givenSingleRegionWithData(temperatureRule(">", "35"), weatherData(new BigDecimal("38")));
        when(alertRecordsService.existsPending(REGION_ID, RULE_ID)).thenReturn(true);

        task.detectAlert();

        verify(alertRecordsService, never()).save(any());
        // 去重命中后不应再发广播
        verify(alertNotificationService, never()).broadcast(any(), any(), any());
    }

    @Test
    @DisplayName("PENDING 记录不存在 → 生成一条，状态为 PENDING 并触发广播")
    void should_create_record_when_triggered_and_not_duplicated() {
        givenSingleRegionWithData(temperatureRule(">", "35"), weatherData(new BigDecimal("38.5")));
        when(alertRecordsService.existsPending(REGION_ID, RULE_ID)).thenReturn(false);

        task.detectAlert();

        ArgumentCaptor<AlertRecords> captor = ArgumentCaptor.forClass(AlertRecords.class);
        verify(alertRecordsService, times(1)).save(captor.capture());
        AlertRecords saved = captor.getValue();
        assertThat(saved.getRegionId()).isEqualTo(REGION_ID);
        assertThat(saved.getAlertRuleId()).isEqualTo(RULE_ID);
        assertThat(saved.getWeatherDataId()).isEqualTo(100L);
        assertThat(saved.getTriggeredValue()).isEqualByComparingTo(new BigDecimal("38.5"));
        assertThat(saved.getIsResolved()).isFalse();
        assertThat(saved.getStatus()).isEqualTo(AlertStatus.PENDING.getCode());
        // 新预警必须广播给管理员
        verify(alertNotificationService, times(1)).broadcast(any(), any(), any());
    }

    @Test
    @DisplayName("未达阈值 → 不生成，也不查去重（避免无谓 DB 查询）")
    void should_not_trigger_when_below_threshold() {
        givenSingleRegionWithData(temperatureRule(">", "35"), weatherData(new BigDecimal("20")));

        task.detectAlert();

        verify(alertRecordsService, never()).save(any());
        verify(alertRecordsService, never()).existsPending(any(), any());
    }

    // ------------------------------------------------------------------
    // 3. 异常兜底
    // ------------------------------------------------------------------

    @Test
    @DisplayName("任何内部异常都被吞掉，不抛给调度框架")
    void should_swallow_exception() {
        when(alertRuleService.listActiveRules()).thenThrow(new RuntimeException("数据库挂了"));

        assertThatCode(() -> task.detectAlert()).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("广播抛异常不影响预警主流程：记录已保存，异常不外溢")
    void should_swallow_broadcast_exception() {
        givenSingleRegionWithData(temperatureRule(">", "35"), weatherData(new BigDecimal("38.5")));
        when(alertRecordsService.existsPending(REGION_ID, RULE_ID)).thenReturn(false);
        doThrow(new RuntimeException("通知服务不可用"))
                .when(alertNotificationService).broadcast(any(), any(), any());

        assertThatCode(() -> task.detectAlert()).doesNotThrowAnyException();

        verify(alertRecordsService, times(1)).save(any());
    }
}
