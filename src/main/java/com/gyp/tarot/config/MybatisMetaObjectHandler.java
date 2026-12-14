package com.gyp.tarot.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.gyp.tarot.enums.AiGuardConstant;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 实体审计字段自动填充处理器，在插入和更新时自动写入时间戳。
 */
@Component
public class MybatisMetaObjectHandler implements MetaObjectHandler {

    /**
     * 插入实体时自动填充创建时间、更新时间及抽牌时间。
     *
     * @param metaObject MyBatis 元对象包装器
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        this.strictInsertFill(metaObject, AiGuardConstant.FIELD_CREATED_AT, LocalDateTime.class, now);
        this.strictInsertFill(metaObject, AiGuardConstant.FIELD_UPDATED_AT, LocalDateTime.class, now);
        this.strictInsertFill(metaObject, AiGuardConstant.FIELD_DRAWN_AT, LocalDateTime.class, now);
    }

    /**
     * 更新实体时强制刷新 {@code updatedAt} 时间戳。
     *
     * @param metaObject MyBatis 元对象包装器
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        if (metaObject.hasSetter(AiGuardConstant.FIELD_UPDATED_AT)) {
            this.setFieldValByName(AiGuardConstant.FIELD_UPDATED_AT, LocalDateTime.now(), metaObject);
        }
    }
}
