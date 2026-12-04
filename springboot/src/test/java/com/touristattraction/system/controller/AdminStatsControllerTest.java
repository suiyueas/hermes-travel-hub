package com.touristattraction.system.controller;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class AdminStatsControllerTest {

    private static long invoke(Object value) {
        Long result = ReflectionTestUtils.invokeMethod(AdminStatsController.class, "toLong", value);
        return result == null ? 0L : result;
    }

    @Test
    void acceptsTimestampAndDate() {
        long expected = 1_700_000_000_000L;
        assertEquals(expected, invoke(new Timestamp(expected)));
        assertEquals(expected, invoke(new Date(expected)));
    }

    @Test
    void acceptsLocalDateTime() {
        LocalDateTime value = LocalDateTime.of(2023, 11, 14, 22, 13, 20);
        long expected = value.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        assertEquals(expected, invoke(value));
    }

    @Test
    void acceptsNumberAndNumericString() {
        assertEquals(123456L, invoke(123456L));
        assertEquals(123456L, invoke("123456"));
    }

    @Test
    void returnsZeroForMissingOrInvalidValues() {
        assertEquals(0L, invoke(null));
        assertEquals(0L, invoke("not-a-number"));
        assertEquals(0L, invoke(new Object()));
    }
}
