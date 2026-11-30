package com.example.booktalk;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;

public final class MybatisTestSupport {

    private static final MybatisConfiguration CONFIG = new MybatisConfiguration();
    private static final MapperBuilderAssistant ASSISTANT = new MapperBuilderAssistant(CONFIG, "");

    private MybatisTestSupport() {
    }

    public static void init(Class<?>... entities) {
        for (Class<?> entity : entities) {
            if (TableInfoHelper.getTableInfo(entity) == null) {
                TableInfoHelper.initTableInfo(ASSISTANT, entity);
            }
        }
    }
}
