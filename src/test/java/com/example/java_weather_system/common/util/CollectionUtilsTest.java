package com.example.java_weather_system.common.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CollectionUtils 单元测试。
 *
 * <p>重点不是"happy path"，而是这个工具类的两个隐含契约：
 * 入参为 null/空集合时返回空 Map（调用方不必判空），
 * 以及 key 重复时 {@code Collectors.toMap} 会抛异常——这一点必须被文档化成测试。
 */
class CollectionUtilsTest {

    /** 测试用最小记录类，避免为了测试引入 Lombok 实体 */
    record Region(Long id, String name) {
    }

    @Test
    @DisplayName("正常列表按 key 转成 Map")
    void should_convert_list_to_map() {
        List<Region> regions = List.of(new Region(1L, "北京"), new Region(2L, "上海"));

        Map<Long, Region> result = CollectionUtils.toMap(regions, Region::id);

        assertThat(result).hasSize(2);
        assertThat(result.get(1L).name()).isEqualTo("北京");
    }

    @Test
    @DisplayName("null 与空集合都返回空 Map，不抛 NPE")
    void should_return_empty_map_for_null_or_empty() {
        List<Region> nullList = null;

        assertThat(CollectionUtils.toMap(nullList, Region::id)).isEmpty();
        assertThat(CollectionUtils.toMap(List.of(), Region::id)).isEmpty();
    }

    @Test
    @DisplayName("key 重复时抛 IllegalStateException：调用方必须先把数据去重")
    void should_throw_when_key_duplicated() {
        List<Region> duplicated = Stream.of(
                new Region(1L, "北京"),
                new Region(1L, "北京-重复")
        ).toList();

        assertThatThrownBy(() -> CollectionUtils.toMap(duplicated, Region::id))
                .isInstanceOf(IllegalStateException.class);
    }
}
