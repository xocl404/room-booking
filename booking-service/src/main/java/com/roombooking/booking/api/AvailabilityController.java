package com.roombooking.booking.api;

import com.roombooking.booking.api.dto.RoomAvailabilityResponse;
import com.roombooking.booking.api.dto.RoomResponse;
import com.roombooking.booking.service.AvailabilityService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping("/api/rooms/{id}/availability")
    public RoomAvailabilityResponse roomAvailability(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return availabilityService.findRoomAvailability(id, from, to);
    }

    @GetMapping("/api/availability")
    public List<RoomAvailabilityResponse> allRoomsAvailability(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return availabilityService.findAllRoomsAvailability(from, to);
    }

    @GetMapping("/api/rooms/free")
    public List<RoomResponse> freeRooms(
            @RequestHeader("X-User-Id") UUID userId, @RequestParam Instant start, @RequestParam Instant end) {
        return availabilityService.findFullyFreeRooms(start, end);
    }
}
