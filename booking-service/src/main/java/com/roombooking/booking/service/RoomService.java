package com.roombooking.booking.service;

import com.roombooking.booking.api.dto.CreateRoomRequest;
import com.roombooking.booking.api.dto.RoomResponse;
import com.roombooking.booking.api.dto.UpdateRoomRequest;
import com.roombooking.booking.domain.Room;
import com.roombooking.booking.exception.AdminAccessRequiredException;
import com.roombooking.booking.exception.RoomNameAlreadyExistsException;
import com.roombooking.booking.exception.RoomNotFoundException;
import com.roombooking.booking.repository.RoomRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomService {

    private final RoomRepository roomRepository;

    public RoomService(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findActiveRooms() {
        return roomRepository.findByActiveTrue().stream().map(RoomMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse findById(UUID roomId) {
        return RoomMapper.toResponse(getRoomOrThrow(roomId));
    }

    @Transactional
    public RoomResponse create(boolean isAdmin, CreateRoomRequest request) {
        requireAdmin(isAdmin);
        Room room = new Room(request.name(), request.capacity());
        return RoomMapper.toResponse(saveOrThrowOnDuplicateName(room, request.name()));
    }

    @Transactional
    public RoomResponse update(boolean isAdmin, UUID roomId, UpdateRoomRequest request) {
        requireAdmin(isAdmin);
        Room room = getRoomOrThrow(roomId);
        if (request.name() != null) {
            room.setName(request.name());
        }
        if (request.capacity() != null) {
            room.setCapacity(request.capacity());
        }
        return RoomMapper.toResponse(saveOrThrowOnDuplicateName(room, room.getName()));
    }

    @Transactional
    public void deactivate(boolean isAdmin, UUID roomId) {
        requireAdmin(isAdmin);
        Room room = getRoomOrThrow(roomId);
        room.setActive(false);
        roomRepository.save(room);
    }

    private void requireAdmin(boolean isAdmin) {
        if (!isAdmin) {
            throw new AdminAccessRequiredException();
        }
    }

    private Room saveOrThrowOnDuplicateName(Room room, String name) {
        try {
            return roomRepository.saveAndFlush(room);
        } catch (DataIntegrityViolationException exception) {
            throw new RoomNameAlreadyExistsException(name);
        }
    }

    private Room getRoomOrThrow(UUID roomId) {
        return roomRepository.findById(roomId).orElseThrow(() -> new RoomNotFoundException(roomId));
    }
}
