package com.belajar.bnirevive.config;

import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Clock yang mengambil waktu dari database (SYSTIMESTAMP), bukan jam JVM.
 * Semua waktu aplikasi jadi satu sumber dengan DB (SYSDATE/SYSTIMESTAMP di SQL).
 * Prasyarat: timezone OS/container server database = Asia/Jakarta, karena
 * wall clock dari CAST(SYSTIMESTAMP AS TIMESTAMP) diinterpretasikan sebagai zona ini.
 */
public class DbClock extends Clock {
    static final String SQL = "SELECT CAST(SYSTIMESTAMP AS TIMESTAMP) FROM DUAL";

    private final JdbcTemplate jdbcTemplate;
    private final ZoneId zone;

    public DbClock(JdbcTemplate jdbcTemplate, ZoneId zone) {
        this.jdbcTemplate = jdbcTemplate;
        this.zone = zone;
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return new DbClock(jdbcTemplate, zone);
    }

    @Override
    public Instant instant() {
        return jdbcTemplate.queryForObject(SQL, (rs, rowNum) -> {
            var timestamp = rs.getTimestamp(1);
            if (timestamp == null) {
                throw new IllegalStateException("Waktu database tidak tersedia");
            }
            return timestamp.toLocalDateTime().atZone(zone).toInstant();
        });
    }
}
