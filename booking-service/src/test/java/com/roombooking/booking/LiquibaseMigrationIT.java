package com.roombooking.booking;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class LiquibaseMigrationIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migrationsApplyCleanlyAndCreateExpectedSchema() {
        Integer roomsTableCount = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_name = 'rooms'", Integer.class);
        Integer bookingsTableCount = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_name = 'bookings'", Integer.class);
        Integer overlapConstraintCount = jdbcTemplate.queryForObject(
                "select count(*) from pg_constraint where conname = 'bookings_no_overlap'", Integer.class);

        assertThat(roomsTableCount).isEqualTo(1);
        assertThat(bookingsTableCount).isEqualTo(1);
        assertThat(overlapConstraintCount).isEqualTo(1);
    }
}
