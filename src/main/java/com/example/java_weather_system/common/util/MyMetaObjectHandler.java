package com.example.java_weather_system.common.util;

import cn.hutool.core.lang.UUID;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        // 如果实体类有 uuid 字段且未赋值，则自动生成
        this.strictInsertFill(metaObject, "uuid", String.class, UUID.randomUUID().toString());
        // 如果还有其他字段如 created_at，也在此填充
        this.strictInsertFill(metaObject, "createdAt", LocalDateTime.class, LocalDateTime.now());
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        // 更新时一般不需要修改 uuid
        // 可填充 updatedAt 等
    }
}
