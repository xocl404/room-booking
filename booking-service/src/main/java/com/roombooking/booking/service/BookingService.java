package com.roombooking.booking.service;

import com.roombooking.booking.api.dto.BookingResponse;
import com.roombooking.booking.api.dto.CreateBookingRequest;
import com.roombooking.booking.config.BookingProperties;
import com.roombooking.booking.domain.Booking;
import com.roombooking.booking.domain.BookingStatus;
import com.roombooking.booking.domain.Room;
import com.roombooking.booking.domain.TimeInterval;
import com.roombooking.booking.event.BookingEventPublisher;
import com.roombooking.booking.exception.AdminAccessRequiredException;
import com.roombooking.booking.exception.BookingAlreadyStartedException;
import com.roombooking.booking.exception.BookingLimitExceededException;
import com.roombooking.booking.exception.BookingNotActiveException;
import com.roombooking.booking.exception.BookingNotFoundException;
import com.roombooking.booking.exception.BookingOverlapException;
import com.roombooking.booking.exception.CancellationDeadlinePassedException;
import com.roombooking.booking.exception.ForbiddenBookingAccessException;
import com.roombooking.booking.exception.RoomInactiveException;
import com.roombooking.booking.exception.RoomNotFoundException;
import com.roombooking.booking.repository.BookingRepository;
import com.roombooking.booking.repository.BookingSpecifications;
import com.roombooking.booking.repository.RoomRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final BookingTimeValidator bookingTimeValidator;
    private final BookingEventPublisher bookingEventPublisher;
    private final BookingProperties bookingProperties;
    private final Clock clock;

    public BookingService(
            BookingRepository bookingRepository,
            RoomRepository roomRepository,
            BookingTimeValidator bookingTimeValidator,
            BookingEventPublisher bookingEventPublisher,
            BookingProperties bookingProperties,
            Clock clock) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.bookingTimeValidator = bookingTimeValidator;
        this.bookingEventPublisher = bookingEventPublisher;
        this.bookingProperties = bookingProperties;
        this.clock = clock;
    }

    @Transactional
    public BookingResponse createBooking(UUID userId, CreateBookingRequest request) {
        bookingTimeValidator.validate(request.startTime(), request.endTime());

        Room room = roomRepository.findByIdForUpdate(request.roomId())
                .orElseThrow(() -> new RoomNotFoundException(request.roomId()));
        if (!room.isActive()) {
            throw new RoomInactiveException(room.getId());
        }

        validateBookingLimit(userId);

        TimeInterval candidateInterval = new TimeInterval(request.startTime(), request.endTime());
        validateNoUserOverlap(userId, candidateInterval);
        validateNoRoomOverlap(room.getId(), candidateInterval);

        Booking booking = new Booking(
                room.getId(), userId, request.startTime(), request.endTime(), request.description(), clock.instant());
        booking = saveOrThrowOnOverlap(booking);

        bookingEventPublisher.publishBookingCreated(booking, room.getName());
        return BookingMapper.toResponse(booking);
    }

    @Transactional
    public void cancelBooking(UUID userId, boolean isAdmin, UUID bookingId) {
        Booking booking = getBookingOrThrow(bookingId);
        if (!isAdmin && !booking.getUserId().equals(userId)) {
            throw new ForbiddenBookingAccessException();
        }
        if (booking.getStatus() != BookingStatus.ACTIVE) {
            throw new BookingNotActiveException();
        }
        Instant now = clock.instant();
        if (!booking.getStartTime().isAfter(now)) {
            throw new BookingAlreadyStartedException();
        }
        Instant cutoff = booking.getStartTime()
                .minus(Duration.ofMinutes(bookingProperties.cancellationCutoffMinutes()));
        if (now.isAfter(cutoff)) {
            throw new CancellationDeadlinePassedException(bookingProperties.cancellationCutoffMinutes());
        }

        Room room = roomRepository.findById(booking.getRoomId())
                .orElseThrow(() -> new RoomNotFoundException(booking.getRoomId()));
        booking.cancel();
        bookingRepository.save(booking);
        bookingEventPublisher.publishBookingCancelled(booking, room.getName());
    }

    @Transactional(readOnly = true)
    public BookingResponse findById(UUID userId, boolean isAdmin, UUID bookingId) {
        Booking booking = getBookingOrThrow(bookingId);
        if (!isAdmin && !booking.getUserId().equals(userId)) {
            throw new ForbiddenBookingAccessException();
        }
        return BookingMapper.toResponse(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> findMyBookings(UUID userId, BookingStatus status, Instant from, Instant to) {
        Specification<Booking> specification =
                applyFilters(BookingSpecifications.hasUserId(userId), status, from, to);
        return bookingRepository.findAll(specification).stream().map(BookingMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> findAllBookings(boolean isAdmin, BookingStatus status, Instant from, Instant to) {
        if (!isAdmin) {
            throw new AdminAccessRequiredException();
        }
        Specification<Booking> specification = applyFilters(Specification.unrestricted(), status, from, to);
        return bookingRepository.findAll(specification).stream().map(BookingMapper::toResponse).toList();
    }

    private void validateBookingLimit(UUID userId) {
        long activeFutureBookings = bookingRepository.countByUserIdAndStatusAndStartTimeAfter(
                userId, BookingStatus.ACTIVE, clock.instant());
        if (activeFutureBookings >= bookingProperties.maxActiveBookingsPerUser()) {
            throw new BookingLimitExceededException(bookingProperties.maxActiveBookingsPerUser());
        }
    }

    private void validateNoUserOverlap(UUID userId, TimeInterval candidateInterval) {
        boolean overlaps = bookingRepository.findByUserIdAndStatus(userId, BookingStatus.ACTIVE).stream()
                .anyMatch(existing -> candidateInterval.overlaps(existing.toTimeInterval()));
        if (overlaps) {
            throw new BookingOverlapException("You already have an active booking overlapping this time");
        }
    }

    private void validateNoRoomOverlap(UUID roomId, TimeInterval candidateInterval) {
        boolean overlaps = bookingRepository.findByRoomIdAndStatus(roomId, BookingStatus.ACTIVE).stream()
                .anyMatch(existing -> candidateInterval.overlaps(existing.toTimeInterval()));
        if (overlaps) {
            throw new BookingOverlapException("Room is already booked for this time");
        }
    }

    private Booking saveOrThrowOnOverlap(Booking booking) {
        try {
            return bookingRepository.saveAndFlush(booking);
        } catch (DataIntegrityViolationException exception) {
            throw new BookingOverlapException("Room is already booked for this time");
        }
    }

    private Specification<Booking> applyFilters(
            Specification<Booking> specification, BookingStatus status, Instant from, Instant to) {
        Specification<Booking> result = specification;
        if (status != null) {
            result = result.and(BookingSpecifications.hasStatus(status));
        }
        if (from != null) {
            result = result.and(BookingSpecifications.startsAfterOrAt(from));
        }
        if (to != null) {
            result = result.and(BookingSpecifications.startsBeforeOrAt(to));
        }
        return result;
    }

    private Booking getBookingOrThrow(UUID bookingId) {
        return bookingRepository.findById(bookingId).orElseThrow(() -> new BookingNotFoundException(bookingId));
    }
}
