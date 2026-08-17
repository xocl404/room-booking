package com.roombooking.booking.api;

import com.roombooking.booking.api.dto.CreateRoomRequest;
import com.roombooking.booking.api.dto.RoomResponse;
import com.roombooking.booking.api.dto.UpdateRoomRequest;
import com.roombooking.booking.service.RoomService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public List<RoomResponse> findActiveRooms(@RequestHeader("X-User-Id") UUID userId) {
        return roomService.findActiveRooms();
    }

    @GetMapping("/{id}")
    public RoomResponse findById(@RequestHeader("X-User-Id") UUID userId, @PathVariable UUID id) {
        return roomService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse create(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-User-Roles") String userRoles,
            @Valid @RequestBody CreateRoomRequest request) {
        return roomService.create(CurrentUserRoles.parse(userRoles).isAdmin(), request);
    }

    @PatchMapping("/{id}")
    public RoomResponse update(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-User-Roles") String userRoles,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRoomRequest request) {
        return roomService.update(CurrentUserRoles.parse(userRoles).isAdmin(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-User-Roles") String userRoles,
            @PathVariable UUID id) {
        roomService.deactivate(CurrentUserRoles.parse(userRoles).isAdmin(), id);
    }
}
