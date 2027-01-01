package com.belajar.bnirevive.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ext.javatime.ser.LocalDateSerializer;
import tools.jackson.databind.ext.javatime.ser.LocalDateTimeSerializer;
import tools.jackson.databind.module.SimpleModule;

import java.time.format.DateTimeFormatter;

/**
 * Format tanggal/waktu JSON yang seragam untuk seluruh API:
 * - LocalDateTime: yyyy-MM-dd'T'HH:mm:ss (tanpa pecahan detik)
 * - LocalDate:     yyyy-MM-dd
 */
@Configuration
public class JacksonConfig {
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Bean
    JsonMapperBuilderCustomizer uniformDateFormatCustomizer() {
        SimpleModule module = new SimpleModule("uniform-date-format");
        module.addSerializer(new LocalDateTimeSerializer(DATE_TIME_FORMAT));
        module.addSerializer(new LocalDateSerializer(DATE_FORMAT));
        return builder -> builder.addModule(module);
    }
}
