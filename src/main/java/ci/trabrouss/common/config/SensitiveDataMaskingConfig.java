package ci.trabrouss.repertoire.common.config;

import ci.trabrouss.repertoire.common.annotation.Sensitive;
import ci.trabrouss.repertoire.common.serializer.SensitiveDataSerializer;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.datatype.jdk8.Jdk8Module;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SensitiveDataMaskingConfig {

    @Bean(name = "loggingObjectMapper")
    public ObjectMapper loggingObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.registerModule(new Jdk8Module());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);

        SimpleModule sensitiveDataModule = new SimpleModule();
        sensitiveDataModule.setSerializerModifier(new BeanSerializerModifier() {
            @Override
            public List<BeanPropertyWriter> changeProperties(SerializationConfig config, BeanDescription beanDesc, List<BeanPropertyWriter> beanProperties) {
                for (BeanPropertyWriter writer : beanProperties) {
                    Sensitive sensitiveAnnotation = writer.getAnnotation(Sensitive.class);
                    if (sensitiveAnnotation != null) {
                        writer.assignSerializer(new SensitiveDataSerializer(sensitiveAnnotation));
                    }
                }
                return beanProperties;
            }
        });
        mapper.registerModule(sensitiveDataModule);

        return mapper;
    }
}

