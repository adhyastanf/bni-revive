package com.belajar.bnirevive.config;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JacksonConfigTest {

    record Sample(LocalDateTime createdAt, LocalDate registeredAt) {
    }

    private String serialize(Sample sample) {
        JsonMapper.Builder builder = JsonMapper.builder().findAndAddModules();
        new JacksonConfig().uniformDateFormatCustomizer().customize(builder);
        return builder.build().writeValueAsString(sample);
    }

    @Test
    void formatLocalDateTimeSelaluTanpaPecahanDetik() {
        String json = serialize(new Sample(LocalDateTime.of(2027, 1, 2, 9, 5, 7, 123_456_000), LocalDate.of(2027, 1, 2)));

        assertEquals("{\"createdAt\":\"2027-01-02T09:05:07\",\"registeredAt\":\"2027-01-02\"}", json);
    }
}
