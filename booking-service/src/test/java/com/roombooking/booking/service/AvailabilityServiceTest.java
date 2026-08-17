package com.roombooking.booking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.roombooking.booking.api.dto.RoomAvailabilityResponse;
import com.roombooking.booking.config.BookingProperties;
import com.roombooking.booking.domain.BookingStatus;
import com.roombooking.booking.domain.Room;
import com.roombooking.booking.repository.BookingRepository;
import com.roombooking.booking.repository.RoomRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    private static final ZoneId WORKSPACE_ZONE = ZoneId.of("Europe/Moscow");
    private static final Instant TODAY_ELEVEN_AM_MOSCOW = Instant.parse("2026-06-10T08:00:00Z");

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private BookingRepository bookingRepository;

    private AvailabilityService availabilityService;
    private UUID roomId;

    @BeforeEach
    void setUp() {
        roomId = UUID.randomUUID();
        Room room = new Room("Test Room", 4);
        room.setId(roomId);
        when(roomRepository.findById(roomId)).thenReturn(Optional.of(room));
        when(bookingRepository.findByRoomIdAndStatus(roomId, BookingStatus.ACTIVE)).thenReturn(List.of());

        BookingProperties properties = new BookingProperties(
                30, 30, 4, 30, 3, 15, 7,
                new BookingProperties.WorkingHours(LocalTime.of(8, 0), LocalTime.of(22, 0)),
                "Europe/Moscow",
                new BookingProperties.Kafka("booking-events"),
                new BookingProperties.Reminder(60, 60000));
        Clock clock = Clock.fixed(TODAY_ELEVEN_AM_MOSCOW, ZoneOffset.UTC);

        availabilityService = new AvailabilityService(
                roomRepository, bookingRepository, new AvailabilityCalculator(), properties, WORKSPACE_ZONE, clock);
    }

    @Test
    void clipsElapsedTimeForToday() {
        LocalDate today = LocalDate.of(2026, 6, 10);

        RoomAvailabilityResponse response = availabilityService.findRoomAvailability(roomId, today, today);

        assertThat(response.freeIntervals()).hasSize(1);
        assertThat(response.freeIntervals().get(0).start()).isEqualTo(TODAY_ELEVEN_AM_MOSCOW);
        assertThat(response.freeIntervals().get(0).end()).isEqualTo(Instant.parse("2026-06-10T19:00:00Z"));
    }

    @Test
    void doesNotClipFutureDaysInThePeriod() {
        LocalDate today = LocalDate.of(2026, 6, 10);
        LocalDate tomorrow = today.plusDays(1);

        RoomAvailabilityResponse response = availabilityService.findRoomAvailability(roomId, today, tomorrow);

        assertThat(response.freeIntervals()).hasSize(2);
        assertThat(response.freeIntervals().get(1).start()).isEqualTo(Instant.parse("2026-06-11T05:00:00Z"));
        assertThat(response.freeIntervals().get(1).end()).isEqualTo(Instant.parse("2026-06-11T19:00:00Z"));
    }
}
