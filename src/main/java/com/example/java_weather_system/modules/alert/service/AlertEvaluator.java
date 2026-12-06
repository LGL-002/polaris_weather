package com.example.java_weather_system.modules.alert.service;

import com.example.java_weather_system.modules.weather.entity.WeatherData;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 预警条件判定器（无状态组件）。
 *
 * <p>把「实测值提取」和「阈值比较」从定时任务里抽出来统一维护，
 * 保证两条链路的判定口径永远一致：
 * <ul>
 *     <li>正向：定时检测任务用 {@link #matches} 判断是否触发新预警；</li>
 *     <li>反向：静默清理任务对同一条 PENDING 记录再次调用 {@link #matches}，
 *     返回 false 即说明实测值已回到阈值安全侧，可自动关闭。</li>
 * </ul>
 * 如果两处各写一份比较逻辑，后续改操作符语义时极易漏改一边，造成「触发了却永远不恢复」的 bug。
 */
@Component
public class AlertEvaluator {

    /** dataType 到中文字段名的映射，用于通知文案组装 */
    private static final Map<String, String> DATA_TYPE_DISPLAY_NAME = Map.of(
            "temperature", "气温",
            "precipitation", "降水量",
            "wind_speed", "风速"
    );

    /** dataType 到计量单位的映射，用于通知文案；未知类型不给单位，避免写错单位误导处置 */
    private static final Map<String, String> DATA_TYPE_UNIT = Map.of(
            "temperature", "°C",
            "precipitation", "mm",
            "wind_speed", "m/s"
    );

    /**
     * 根据 dataType 从气象数据中提取对应字段值。
     *
     * <p>每一项都要判空：气象数据字段允许为空（例如只测温度、不测降水的站点），
     * 直接 doubleValue() 会抛 NPE 把整个定时任务打断。字段缺失返回 null，
     * 由调用方跳过该区域（既不触发告警，也不判定恢复）。
     *
     * @param data     区域最新气象数据
     * @param dataType 规则数据类型：temperature / precipitation / wind_speed
     * @return 实测值；字段缺失或类型未知返回 null
     */
    public Double extractValue(WeatherData data, String dataType) {
        if (data == null || dataType == null) {
            return null;
        }
        BigDecimal value = switch (dataType) {
            case "temperature" -> data.getTemperature();
            case "precipitation" -> data.getPrecipitation();
            case "wind_speed" -> data.getWindSpeed();
            default -> null;
        };
        return value == null ? null : value.doubleValue();
    }

    /**
     * 按规则操作符比较实测值与阈值。
     *
     * @param value     实测值
     * @param operator  操作符，DB CHECK 限定为 &gt; &lt; &gt;= &lt;= =
     * @param threshold 阈值
     * @return true 表示仍满足触发条件；未知操作符按不触发处理（保守策略，避免误告警）
     */
    public boolean matches(Double value, String operator, Double threshold) {
        if (value == null || threshold == null || operator == null) {
            return false;
        }
        return switch (operator) {
            case ">" -> value > threshold;
            case "<" -> value < threshold;
            case ">=" -> value >= threshold;
            case "<=" -> value <= threshold;
            case "=" -> value.equals(threshold);
            default -> false;
        };
    }

    /**
     * dataType 的中文名，通知文案使用；未知类型原样返回 code，保证文案不为 null。
     */
    public String displayNameOf(String dataType) {
        return DATA_TYPE_DISPLAY_NAME.getOrDefault(dataType, dataType);
    }

    /**
     * dataType 的计量单位；未知类型返回空串，文案拼接时不会出现 null。
     */
    public String unitOf(String dataType) {
        return DATA_TYPE_UNIT.getOrDefault(dataType, "");
    }
}
