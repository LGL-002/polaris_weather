package com.example.java_weather_system.infrastructure.qweather;


import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.example.java_weather_system.common.exception.BusinessException;
import com.example.java_weather_system.common.exception.ResultCode;
import com.example.java_weather_system.infrastructure.qweather.DTO.CityInfoDTO;
import com.example.java_weather_system.modules.weather.DTO.forecast.response.DailyForecastResponseDTO;
import com.example.java_weather_system.modules.weather.DTO.data.response.WeatherDataCurrentResponseDTO;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
@Slf4j
@Component
public class QWeatherClient {

    private final QWeatherConfig qWeatherConfig;
    private final ObjectMapper objectMapper;

    public QWeatherClient(QWeatherConfig qWeatherConfig) {
        this.qWeatherConfig = qWeatherConfig;
        this.objectMapper = new ObjectMapper();
        // ✅ 注册 Java 8 时间模块
        this.objectMapper.registerModule(new JavaTimeModule());
        // 禁用时间戳格式，使用 ISO 8601
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        // 忽略未知属性，增强容错
        this.objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    //城市搜索
    public List<CityInfoDTO> searchCity(String name) {
        String url = UriComponentsBuilder.fromHttpUrl(qWeatherConfig.getGeoHost() + qWeatherConfig.getCityLookup())
                .queryParam("location", name)
                .toUriString();

        try (HttpResponse response = HttpRequest.get(url)
                .header("X-QW-Api-Key", qWeatherConfig.getKey())
                .timeout(10000)
                .execute()) {
            String json = response.body();  // 🟢 自动解压
            return parseCityList(json);
        } catch (Exception e) {
            throw new RuntimeException("和风天气 API 调用失败", e);
        }
    }

    //获取天气预报
    public List<DailyForecastResponseDTO> getWeatherForecast(BigDecimal lat, BigDecimal lon, Integer days) {
        // ✅ 限制天数，V1 接口上限为 10
        int safeDays = (days == null || days < 1) ? 7 : Math.min(days, 10);
        String url = UriComponentsBuilder.fromHttpUrl(qWeatherConfig.getGeoHost() + qWeatherConfig.getWeatherForecast())
                .pathSegment(lat.toPlainString(), lon.toPlainString())
                .queryParamIfPresent("days", Optional.of(safeDays))
                .queryParam("localTime", true)   // 返回本地时间
                .toUriString();
        log.info(url);
        try (HttpResponse response = HttpRequest.get(url)
                .header("X-QW-Api-Key", qWeatherConfig.getKey())
                .timeout(10000)
                .execute()) {

            // ✅ 新增：先校验 HTTP 状态码
            if (!response.isOk()) {
                String body = response.body();
                log.error("和风天气预报请求失败: status={}, url={}, body={}",
                        response.getStatus(), url, body);
                throw new BusinessException(ResultCode.WEATHER_API_ERROR,
                        "和风天气预报请求失败，HTTP " + response.getStatus());
            }
            String json = response.body();  // 🟢 自动解压
            log.debug("和风天气预报原始响应: {}", json);
            return parseWeatherForecast(json);
        } catch (Exception e) {
            throw new RuntimeException("和风天气 API 调用失败", e);
        }
    }

    /**
     * 获取指定经纬度的实时天气数据
     * @param lat 纬度（十进制，最多两位小数）
     * @param lon 经度（十进制，最多两位小数）
     * @return 实时天气数据
     */
    public WeatherDataCurrentResponseDTO getCurrentWeather(BigDecimal lat, BigDecimal lon) {
        String url = UriComponentsBuilder.fromHttpUrl(qWeatherConfig.getGeoHost() + qWeatherConfig.getWeatherData() +"/" + lat + "/" + lon)
                .queryParam("localTime", true)
                .toUriString();
        try (HttpResponse response = HttpRequest.get(url)
                .header("X-QW-Api-Key", qWeatherConfig.getKey())
                .timeout(10000)
                .execute()) {
            String json = response.body();  // 🟢 自动解压
            return parseWeatherCurrent(json);
        } catch (Exception e) {
            throw new RuntimeException("和风天气 API 调用失败", e);
        }
    }

    //解析城市搜索结果
    private List<CityInfoDTO> parseCityList(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            String code = root.path("code").asText();
            if (!"200".equals(code)) {
                throw new RuntimeException("和风天气 GeoAPI 错误: code=" + code + ", msg=" + root.path("msg").asText());
            }

            List<CityInfoDTO> result = new ArrayList<>();
            for (JsonNode node : root.path("location")) {
                CityInfoDTO city = CityInfoDTO.builder()
                        .name(node.path("name").asText())
                        .id(node.path("id").asText())
                        .lat(new BigDecimal(node.path("lat").asText()))
                        .lon(new BigDecimal(node.path("lon").asText()))
                        .landType(node.path("type").asText())
                        .build();
                result.add(city);
            }
            return result;
        } catch (Exception e) {
            throw new RuntimeException("解析和风天气 GeoAPI 响应失败: " + e.getMessage(), e);
        }
    }

    //解析天气预报结果
    private List<DailyForecastResponseDTO> parseWeatherForecast(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            // ✅ 新增：和风错误对象检查
            if (root.has("error")) {
                String title = root.path("error").path("title").asText();
                String detail = root.path("error").path("detail").asText();
                throw new BusinessException(ResultCode.WEATHER_API_ERROR,
                        "和风天气接口报错: " + title + " - " + detail);
            }

            // 解析 days 数组
            JsonNode daysNode = root.path("days");
            if (!daysNode.isArray() || daysNode.isEmpty()) {
                // ✅ 把原始 json 截断后放入异常，方便定位
                String preview = json.length() > 500 ? json.substring(0, 500) + "..." : json;
                throw new BusinessException(ResultCode.WEATHER_API_ERROR,
                        "和风天气响应缺少 days 数组，原始响应: " + preview);
            }
            List<DailyForecastResponseDTO> result = new ArrayList<>();
            for (JsonNode node : daysNode) {
                DailyForecastResponseDTO day = objectMapper.treeToValue(node, DailyForecastResponseDTO.class);
                result.add(day);
            }
            return result;
        }catch (Exception e){
            throw new RuntimeException("解析和风天气每日预报响应失败: " + e.getMessage(), e);
        }
    }

    /**
     * 解析实时天气数据
     */
    private WeatherDataCurrentResponseDTO parseWeatherCurrent(String json) {
        try {
            return objectMapper.readValue(json, WeatherDataCurrentResponseDTO.class);
        }catch (Exception e){
            throw new RuntimeException("解析和风天气实时天气响应失败: " + e.getMessage(), e);
        }
    }
}
