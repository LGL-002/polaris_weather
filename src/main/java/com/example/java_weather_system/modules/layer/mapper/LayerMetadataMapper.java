package com.example.java_weather_system.modules.layer.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.java_weather_system.modules.layer.entity.LayerMetadata;
import org.apache.ibatis.annotations.Mapper;

/**
 * 图层元数据 Mapper。
 *
 * <p>只需继承 {@link BaseMapper}，所有 CRUD + 分页由 MyBatis-Plus 提供。
 */
@Mapper
public interface LayerMetadataMapper extends BaseMapper<LayerMetadata> {
}
