package com.belajar.bnirevive.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Sumber waktu tunggal untuk seluruh aplikasi: waktu diambil dari database
 * ({@link DbClock}) lalu ditampilkan dalam zona Asia/Jakarta.
 * Gunakan {@code LocalDateTime.now(clock)}.
 */
@Configuration
public class TimeConfig {
    public static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    @Bean
    public Clock businessClock(JdbcTemplate jdbcTemplate) {
        return new DbClock(jdbcTemplate, ZONE);
    }
}
