package com.example.java_weather_system.modules.raster.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.java_weather_system.modules.raster.entity.RasterData;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.java_weather_system.modules.raster.entity.RasterData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 栅格数据 Mapper。
 *
 * <p>大部分操作可用 {@link BaseMapper} 提供的方法；
 * 只有状态机相关的更新单独封装，避免每次手写 SQL。
 */
@Mapper
public interface RasterDataMapper extends BaseMapper<RasterData> {

    /**
     * 更新状态（含时间戳和错误信息）。
     *
     * <p>封装此方法避免在多处 update 中遗漏 {@code updated_at} 字段。
     */
    @Update("""
        UPDATE raster_data
        SET status = #{status},
            error_message = #{errorMessage},
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id}
    """)
    int updateStatus(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("errorMessage") String errorMessage);

    /**
     * 软删除。
     */
    @Update("""
        UPDATE raster_data
        SET is_deleted = true,
            deleted_at = CURRENT_TIMESTAMP,
            updated_at = CURRENT_TIMESTAMP
        WHERE id = #{id} AND is_deleted = false
    """)
    int softDeleteById(@Param("id") Long id);
}
