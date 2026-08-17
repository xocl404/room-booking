package com.roombooking.booking.service;

import com.roombooking.booking.api.dto.FreeInterval;
import com.roombooking.booking.api.dto.RoomAvailabilityResponse;
import com.roombooking.booking.api.dto.RoomResponse;
import com.roombooking.booking.config.BookingProperties;
import com.roombooking.booking.domain.Booking;
import com.roombooking.booking.domain.BookingStatus;
import com.roombooking.booking.domain.Room;
import com.roombooking.booking.domain.TimeInterval;
import com.roombooking.booking.exception.AvailabilityPeriodTooLongException;
import com.roombooking.booking.exception.InvalidTimeRangeException;
import com.roombooking.booking.exception.RoomNotFoundException;
import com.roombooking.booking.repository.BookingRepository;
import com.roombooking.booking.repository.RoomRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityService {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final AvailabilityCalculator availabilityCalculator;
    private final BookingProperties bookingProperties;
    private final ZoneId workspaceZoneId;
    private final Clock clock;

    public AvailabilityService(
            RoomRepository roomRepository,
            BookingRepository bookingRepository,
            AvailabilityCalculator availabilityCalculator,
            BookingProperties bookingProperties,
            ZoneId workspaceZoneId,
            Clock clock) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.availabilityCalculator = availabilityCalculator;
        this.bookingProperties = bookingProperties;
        this.workspaceZoneId = workspaceZoneId;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public RoomAvailabilityResponse findRoomAvailability(UUID roomId, LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        Room room = roomRepository.findById(roomId).orElseThrow(() -> new RoomNotFoundException(roomId));
        List<TimeInterval> freeIntervals = freeIntervalsForRoom(room, from, to);
        return new RoomAvailabilityResponse(room.getId(), room.getName(), toDto(freeIntervals));
    }

    @Transactional(readOnly = true)
    public List<RoomAvailabilityResponse> findAllRoomsAvailability(LocalDate from, LocalDate to) {
        validatePeriod(from, to);
        return roomRepository.findByActiveTrue().stream()
                .map(room -> new RoomAvailabilityResponse(
                        room.getId(), room.getName(), toDto(freeIntervalsForRoom(room, from, to))))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findFullyFreeRooms(Instant start, Instant end) {
        if (!start.isBefore(end)) {
            throw new InvalidTimeRangeException("'start' must be before 'end'");
        }
        TimeInterval candidate = new TimeInterval(start, end);
        return roomRepository.findByActiveTrue().stream()
                .filter(room -> bookingRepository.findByRoomIdAndStatus(room.getId(), BookingStatus.ACTIVE).stream()
                        .noneMatch(booking -> candidate.overlaps(booking.toTimeInterval())))
                .map(RoomMapper::toResponse)
                .toList();
    }

    private List<TimeInterval> freeIntervalsForRoom(Room room, LocalDate from, LocalDate to) {
        List<Booking> bookings = bookingRepository.findByRoomIdAndStatus(room.getId(), BookingStatus.ACTIVE);
        List<TimeInterval> busyIntervals = bookings.stream().map(Booking::toTimeInterval).toList();
        Duration minimumFreeDuration = Duration.ofMinutes(bookingProperties.minDurationMinutes());
        LocalDate today = LocalDate.now(clock.withZone(workspaceZoneId));

        List<TimeInterval> result = new ArrayList<>();
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            TimeInterval dayWindow = workingHoursWindow(day);
            Instant effectiveStart = dayWindow.start();
            if (day.equals(today) && clock.instant().isAfter(effectiveStart)) {
                effectiveStart = clock.instant();
            }
            if (effectiveStart.isBefore(dayWindow.end())) {
                TimeInterval effectiveWindow = new TimeInterval(effectiveStart, dayWindow.end());
                result.addAll(availabilityCalculator.computeFreeIntervals(
                        effectiveWindow, busyIntervals, minimumFreeDuration));
            }
        }
        return result;
    }

    private TimeInterval workingHoursWindow(LocalDate day) {
        var workingHours = bookingProperties.workingHours();
        Instant start = ZonedDateTime.of(day, workingHours.start(), workspaceZoneId).toInstant();
        Instant end = ZonedDateTime.of(day, workingHours.end(), workspaceZoneId).toInstant();
        return new TimeInterval(start, end);
    }

    private void validatePeriod(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new InvalidTimeRangeException("'from' must not be after 'to'");
        }
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        if (days > bookingProperties.maxAvailabilityPeriodDays()) {
            throw new AvailabilityPeriodTooLongException(bookingProperties.maxAvailabilityPeriodDays());
        }
    }

    private List<FreeInterval> toDto(List<TimeInterval> intervals) {
        return intervals.stream().map(interval -> new FreeInterval(interval.start(), interval.end())).toList();
    }
}
