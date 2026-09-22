package com.example.java_weather_system.modules.region.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.java_weather_system.modules.region.entity.Region;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RegionMapper extends BaseMapper<Region> {
}
