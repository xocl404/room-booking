package com.roombooking.booking.api;

import com.roombooking.booking.api.dto.BookingResponse;
import com.roombooking.booking.api.dto.CreateBookingRequest;
import com.roombooking.booking.domain.BookingStatus;
import com.roombooking.booking.service.BookingService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(
            @RequestHeader("X-User-Id") UUID userId, @Valid @RequestBody CreateBookingRequest request) {
        return bookingService.createBooking(userId, request);
    }

    @GetMapping("/my")
    public List<BookingResponse> findMyBookings(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return bookingService.findMyBookings(userId, status, from, to);
    }

    @GetMapping("/{id}")
    public BookingResponse findById(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-User-Roles") String userRoles,
            @PathVariable UUID id) {
        return bookingService.findById(userId, CurrentUserRoles.parse(userRoles).isAdmin(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-User-Roles") String userRoles,
            @PathVariable UUID id) {
        bookingService.cancelBooking(userId, CurrentUserRoles.parse(userRoles).isAdmin(), id);
    }

    @GetMapping
    public List<BookingResponse> findAllBookings(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-User-Roles") String userRoles,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return bookingService.findAllBookings(CurrentUserRoles.parse(userRoles).isAdmin(), status, from, to);
    }
}
