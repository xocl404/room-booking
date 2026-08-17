package com.roombooking.booking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.roombooking.booking.api.dto.BookingResponse;
import com.roombooking.booking.api.dto.CreateBookingRequest;
import com.roombooking.booking.config.BookingProperties;
import com.roombooking.booking.domain.Booking;
import com.roombooking.booking.domain.BookingStatus;
import com.roombooking.booking.domain.Room;
import com.roombooking.booking.event.BookingEventPublisher;
import com.roombooking.booking.exception.BookingAlreadyStartedException;
import com.roombooking.booking.exception.BookingLimitExceededException;
import com.roombooking.booking.exception.BookingNotActiveException;
import com.roombooking.booking.exception.BookingOverlapException;
import com.roombooking.booking.exception.CancellationDeadlinePassedException;
import com.roombooking.booking.exception.ForbiddenBookingAccessException;
import com.roombooking.booking.exception.RoomInactiveException;
import com.roombooking.booking.exception.RoomNotFoundException;
import com.roombooking.booking.repository.BookingRepository;
import com.roombooking.booking.repository.RoomRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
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
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-06-10T08:00:00Z");

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private BookingEventPublisher bookingEventPublisher;

    private BookingProperties properties;
    private BookingService bookingService;
    private UUID userId;
    private UUID roomId;
    private Room activeRoom;

    @BeforeEach
    void setUp() {
        properties = new BookingProperties(
                30, 30, 4, 30, 3, 15, 7,
                new BookingProperties.WorkingHours(LocalTime.of(8, 0), LocalTime.of(22, 0)),
                "Europe/Moscow",
                new BookingProperties.Kafka("booking-events"),
                new BookingProperties.Reminder(60, 60000));
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        BookingTimeValidator timeValidator = new BookingTimeValidator(properties, clock, ZoneId.of("Europe/Moscow"));
        bookingService = new BookingService(
                bookingRepository, roomRepository, timeValidator, bookingEventPublisher, properties, clock);

        userId = UUID.randomUUID();
        roomId = UUID.randomUUID();
        activeRoom = new Room("Room A", 4);
        activeRoom.setId(roomId);
    }

    private CreateBookingRequest validRequest() {
        Instant start = FIXED_NOW.plusSeconds(3600);
        Instant end = start.plusSeconds(3600);
        return new CreateBookingRequest(roomId, start, end, "Demo");
    }

    private void stubNoLimitAndNoOverlaps() {
        lenient()
                .when(bookingRepository.countByUserIdAndStatusAndStartTimeAfter(
                        eq(userId), eq(BookingStatus.ACTIVE), any()))
                .thenReturn(0L);
        lenient().when(bookingRepository.findByUserIdAndStatus(userId, BookingStatus.ACTIVE)).thenReturn(List.of());
        lenient().when(bookingRepository.findByRoomIdAndStatus(roomId, BookingStatus.ACTIVE)).thenReturn(List.of());
    }

    @Test
    void createsBookingWhenAllRulesAreSatisfied() {
        stubNoLimitAndNoOverlaps();
        when(roomRepository.findByIdForUpdate(roomId)).thenReturn(Optional.of(activeRoom));
        when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = bookingService.createBooking(userId, validRequest());

        assertThat(response.status()).isEqualTo(BookingStatus.ACTIVE);
        assertThat(response.userId()).isEqualTo(userId);
        verify(bookingEventPublisher).publishBookingCreated(any(Booking.class), eq("Room A"));
    }

    @Test
    void rejectsBookingForNonExistentRoom() {
        when(roomRepository.findByIdForUpdate(roomId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.createBooking(userId, validRequest()))
                .isInstanceOf(RoomNotFoundException.class);
    }

    @Test
    void rejectsBookingForInactiveRoom() {
        activeRoom.setActive(false);
        when(roomRepository.findByIdForUpdate(roomId)).thenReturn(Optional.of(activeRoom));

        assertThatThrownBy(() -> bookingService.createBooking(userId, validRequest()))
                .isInstanceOf(RoomInactiveException.class);
    }

    @Test
    void allowsThirdActiveFutureBookingAtLimitBoundary() {
        when(roomRepository.findByIdForUpdate(roomId)).thenReturn(Optional.of(activeRoom));
        when(bookingRepository.countByUserIdAndStatusAndStartTimeAfter(eq(userId), eq(BookingStatus.ACTIVE), any()))
                .thenReturn(2L);
        when(bookingRepository.findByUserIdAndStatus(userId, BookingStatus.ACTIVE)).thenReturn(List.of());
        when(bookingRepository.findByRoomIdAndStatus(roomId, BookingStatus.ACTIVE)).thenReturn(List.of());
        when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(bookingService.createBooking(userId, validRequest())).isNotNull();
    }

    @Test
    void rejectsFourthActiveFutureBookingAtLimitBoundary() {
        when(roomRepository.findByIdForUpdate(roomId)).thenReturn(Optional.of(activeRoom));
        when(bookingRepository.countByUserIdAndStatusAndStartTimeAfter(eq(userId), eq(BookingStatus.ACTIVE), any()))
                .thenReturn(3L);

        assertThatThrownBy(() -> bookingService.createBooking(userId, validRequest()))
                .isInstanceOf(BookingLimitExceededException.class);
    }

    @Test
    void rejectsBookingOverlappingUsersOwnBookingInAnotherRoom() {
        when(roomRepository.findByIdForUpdate(roomId)).thenReturn(Optional.of(activeRoom));
        when(bookingRepository.countByUserIdAndStatusAndStartTimeAfter(eq(userId), eq(BookingStatus.ACTIVE), any()))
                .thenReturn(0L);
        Booking overlappingElsewhere = new Booking(
                UUID.randomUUID(), userId, FIXED_NOW.plusSeconds(3600), FIXED_NOW.plusSeconds(7200), null, FIXED_NOW);
        when(bookingRepository.findByUserIdAndStatus(userId, BookingStatus.ACTIVE))
                .thenReturn(List.of(overlappingElsewhere));

        assertThatThrownBy(() -> bookingService.createBooking(userId, validRequest()))
                .isInstanceOf(BookingOverlapException.class);
        verify(bookingRepository, never()).findByRoomIdAndStatus(any(), any());
    }

    @Test
    void rejectsBookingOverlappingExistingBookingInSameRoom() {
        when(roomRepository.findByIdForUpdate(roomId)).thenReturn(Optional.of(activeRoom));
        when(bookingRepository.countByUserIdAndStatusAndStartTimeAfter(eq(userId), eq(BookingStatus.ACTIVE), any()))
                .thenReturn(0L);
        when(bookingRepository.findByUserIdAndStatus(userId, BookingStatus.ACTIVE)).thenReturn(List.of());
        Booking overlappingInRoom = new Booking(
                roomId, UUID.randomUUID(), FIXED_NOW.plusSeconds(3600), FIXED_NOW.plusSeconds(7200), null, FIXED_NOW);
        when(bookingRepository.findByRoomIdAndStatus(roomId, BookingStatus.ACTIVE))
                .thenReturn(List.of(overlappingInRoom));

        assertThatThrownBy(() -> bookingService.createBooking(userId, validRequest()))
                .isInstanceOf(BookingOverlapException.class);
    }

    @Test
    void convertsExcludeConstraintViolationIntoOverlapException() {
        stubNoLimitAndNoOverlaps();
        when(roomRepository.findByIdForUpdate(roomId)).thenReturn(Optional.of(activeRoom));
        when(bookingRepository.saveAndFlush(any(Booking.class)))
                .thenThrow(new DataIntegrityViolationException("conflict"));

        assertThatThrownBy(() -> bookingService.createBooking(userId, validRequest()))
                .isInstanceOf(BookingOverlapException.class);
    }

    private Booking activeBookingOwnedBy(UUID owner, Instant startTime) {
        Booking booking = new Booking(
                roomId, owner, startTime, startTime.plusSeconds(3600), null, FIXED_NOW.minusSeconds(3600));
        booking.setId(UUID.randomUUID());
        return booking;
    }

    @Test
    void rejectsCancellationByNonOwner() {
        Booking booking = activeBookingOwnedBy(UUID.randomUUID(), FIXED_NOW.plusSeconds(7200));
        when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(userId, false, booking.getId()))
                .isInstanceOf(ForbiddenBookingAccessException.class);
    }

    @Test
    void allowsAdminToCancelSomeoneElsesBooking() {
        Booking booking = activeBookingOwnedBy(UUID.randomUUID(), FIXED_NOW.plusSeconds(7200));
        when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));
        when(roomRepository.findById(roomId)).thenReturn(Optional.of(activeRoom));

        bookingService.cancelBooking(userId, true, booking.getId());

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void rejectsCancellationOfAlreadyCancelledBooking() {
        Booking booking = activeBookingOwnedBy(userId, FIXED_NOW.plusSeconds(7200));
        booking.cancel();
        when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(userId, false, booking.getId()))
                .isInstanceOf(BookingNotActiveException.class);
    }

    @Test
    void rejectsCancellationOfBookingThatAlreadyStarted() {
        Booking booking = activeBookingOwnedBy(userId, FIXED_NOW.minusSeconds(1800));
        when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(userId, false, booking.getId()))
                .isInstanceOf(BookingAlreadyStartedException.class);
    }

    @Test
    void allowsCancellationExactlyAtFifteenMinuteCutoffBoundary() {
        Booking booking = activeBookingOwnedBy(userId, FIXED_NOW.plus(Duration.ofMinutes(15)));
        when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));
        when(roomRepository.findById(roomId)).thenReturn(Optional.of(activeRoom));

        bookingService.cancelBooking(userId, false, booking.getId());

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(bookingRepository, times(1)).save(booking);
        verify(bookingEventPublisher).publishBookingCancelled(booking, "Room A");
    }

    @Test
    void rejectsCancellationPastFifteenMinuteCutoffBoundary() {
        Booking booking = activeBookingOwnedBy(userId, FIXED_NOW.plus(Duration.ofMinutes(14)));
        when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(userId, false, booking.getId()))
                .isInstanceOf(CancellationDeadlinePassedException.class);
    }

    @Test
    void rejectsViewingSomeoneElsesBookingWithoutAdminRole() {
        Booking booking = activeBookingOwnedBy(UUID.randomUUID(), FIXED_NOW.plusSeconds(7200));
        when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.findById(userId, false, booking.getId()))
                .isInstanceOf(ForbiddenBookingAccessException.class);
    }

    @Test
    void allowsAdminToViewSomeoneElsesBooking() {
        Booking booking = activeBookingOwnedBy(UUID.randomUUID(), FIXED_NOW.plusSeconds(7200));
        when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));

        BookingResponse response = bookingService.findById(userId, true, booking.getId());

        assertThat(response.id()).isEqualTo(booking.getId());
    }

    @Test
    void rejectsListingAllBookingsWithoutAdminRole() {
        assertThatThrownBy(() -> bookingService.findAllBookings(false, null, null, null))
                .isInstanceOf(com.roombooking.booking.exception.AdminAccessRequiredException.class);
    }
}
