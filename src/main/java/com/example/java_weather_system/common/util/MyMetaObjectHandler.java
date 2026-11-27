package com.example.java_weather_system.common.util;

import cn.hutool.core.lang.UUID;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        // 如果实体类有 uuid 字段且未赋值，则自动生成
        this.strictInsertFill(metaObject, "uuid", String.class, UUID.randomUUID().toString());
        // createdAt 必须用 OffsetDateTime 填充：strictInsertFill 会比对字段声明类型，
        // 用 LocalDateTime 时类型不匹配会被静默跳过，导致 created_at 入库为 null
        this.strictInsertFill(metaObject, "createdAt", OffsetDateTime.class, OffsetDateTime.now());
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        // 更新时一般不需要修改 uuid
        // 可填充 updatedAt 等
    }
}
