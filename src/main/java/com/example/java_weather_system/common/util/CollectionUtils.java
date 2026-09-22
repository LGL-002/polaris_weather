package com.example.java_weather_system.common.util;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class CollectionUtils {

    /**
     * 将 List 转换为 Map（key 由指定函数提取）
     */
    public static <T, K> Map<K, T> toMap(List<T> list, Function<T, K> keyMapper) {
        if (list == null || list.isEmpty()) {
            return Map.of(); // 返回空 Map，避免 NPE
        }
        return list.stream().collect(Collectors.toMap(keyMapper, Function.identity()));
    }
}
