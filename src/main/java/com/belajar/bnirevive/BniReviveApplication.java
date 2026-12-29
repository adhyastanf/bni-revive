package com.belajar.bnirevive;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAccessor;
import java.util.Optional;

@SpringBootApplication
@EnableScheduling
@EnableJpaAuditing(dateTimeProviderRef = "asiaJakartaDateTimeProvider")
public class BniReviveApplication {

    @Bean
    public DateTimeProvider asiaJakartaDateTimeProvider() {
        return () -> Optional.<TemporalAccessor>of(
                LocalDateTime.now(ZoneId.of("Asia/Jakarta")));
    }

    public static void main(String[] args) {
        SpringApplication.run(BniReviveApplication.class, args);
    }

}
