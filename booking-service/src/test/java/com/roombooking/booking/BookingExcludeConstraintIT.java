package com.roombooking.booking;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

class BookingExcludeConstraintIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void databaseRejectsOverlappingActiveBookingsInsertedDirectly() {
        UUID roomId = UUID.randomUUID();
        jdbcTemplate.update(
                "insert into rooms (id, name, capacity, active) values (?, ?, ?, ?)",
                roomId, "Direct Insert Room " + roomId, 4, true);

        ZonedDateTime tomorrowAtTen = ZonedDateTime.now(ZoneId.of("Europe/Moscow"))
                .plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);
        Instant start = tomorrowAtTen.toInstant();
        Instant end = start.plusSeconds(3600);
        insertActiveBooking(roomId, start, end);

        Instant overlappingStart = start.plusSeconds(1800);
        Instant overlappingEnd = end.plusSeconds(1800);

        assertThatThrownBy(() -> insertActiveBooking(roomId, overlappingStart, overlappingEnd))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private void insertActiveBooking(UUID roomId, Instant start, Instant end) {
        jdbcTemplate.update(
                "insert into bookings (id, room_id, user_id, start_time, end_time, status, reminder_sent, created_at) "
                        + "values (?, ?, ?, ?, ?, 'ACTIVE', false, ?)",
                UUID.randomUUID(),
                roomId,
                UUID.randomUUID(),
                Timestamp.from(start),
                Timestamp.from(end),
                Timestamp.from(Instant.now()));
    }
}
