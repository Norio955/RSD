package com.sumdu.travelerapi.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.type.format.jackson.JacksonJsonFormatMapper;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HibernateJsonConfig {

    @Bean
    public HibernatePropertiesCustomizer jsonFormatMapperCustomizer(
            ObjectMapper objectMapper
    ) {
        return properties -> {
            ObjectMapper jsonMapper = objectMapper.copy();

            jsonMapper.enable(
                    DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS
            );

            properties.put(
                    AvailableSettings.JSON_FORMAT_MAPPER,
                    new JacksonJsonFormatMapper(jsonMapper)
            );
        };
    }
}