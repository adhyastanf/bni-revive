package com.belajar.bnirevive.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DbClockTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @SuppressWarnings("unchecked")
    private void stubDbWallClock(LocalDateTime dbDateTime) throws Exception {
        ResultSet rs = org.mockito.Mockito.mock(ResultSet.class);
        when(rs.getTimestamp(1)).thenReturn(Timestamp.valueOf(dbDateTime));
        when(jdbcTemplate.queryForObject(eq(DbClock.SQL), any(RowMapper.class)))
                .thenAnswer(invocation -> ((RowMapper<?>) invocation.getArgument(1)).mapRow(rs, 0));
    }

    @Test
    void instantDiambilDariWaktuDatabase() throws Exception {
        // Server DB terkunci Asia/Jakarta: 09:00 WIB = 02:00 UTC
        stubDbWallClock(LocalDateTime.of(2027, 1, 2, 9, 0, 0));
        DbClock clock = new DbClock(jdbcTemplate, ZoneId.of("Asia/Jakarta"));

        assertEquals(Instant.parse("2027-01-02T02:00:00Z"), clock.instant());
        assertEquals(LocalDateTime.of(2027, 1, 2, 9, 0), LocalDateTime.now(clock));
    }
}
