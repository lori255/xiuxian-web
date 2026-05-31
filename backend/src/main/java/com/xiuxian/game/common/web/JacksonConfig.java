package com.xiuxian.game.common.web;

import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.util.List;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer idFieldsAsStringCustomizer() {
        return builder -> builder.modulesToInstall(idFieldsAsStringModule());
    }

    SimpleModule idFieldsAsStringModule() {
        SimpleModule module = new SimpleModule();
        module.setSerializerModifier(new BeanSerializerModifier() {
            @Override
            public List<BeanPropertyWriter> changeProperties(
                    SerializationConfig config,
                    com.fasterxml.jackson.databind.BeanDescription beanDesc,
                    List<BeanPropertyWriter> beanProperties
            ) {
                for (BeanPropertyWriter writer : beanProperties) {
                    if (isIdProperty(writer.getName()) && isLongProperty(writer)) {
                        writer.assignSerializer(ToStringSerializer.instance);
                    }
                }
                return beanProperties;
            }
        });
        return module;
    }

    private boolean isIdProperty(String name) {
        return "id".equals(name) || name.endsWith("Id");
    }

    private boolean isLongProperty(BeanPropertyWriter writer) {
        Class<?> rawClass = writer.getType().getRawClass();
        return Long.class.equals(rawClass) || Long.TYPE.equals(rawClass);
    }
}
