package com.roombooking.booking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.roombooking.booking.api.dto.CreateRoomRequest;
import com.roombooking.booking.domain.Room;
import com.roombooking.booking.exception.AdminAccessRequiredException;
import com.roombooking.booking.exception.RoomNameAlreadyExistsException;
import com.roombooking.booking.exception.RoomNotFoundException;
import com.roombooking.booking.repository.RoomRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class RoomServiceTest {

    @Mock
    private RoomRepository roomRepository;

    private RoomService roomService;

    @BeforeEach
    void setUp() {
        roomService = new RoomService(roomRepository);
    }

    @Test
    void createsRoomSuccessfully() {
        when(roomRepository.saveAndFlush(any(Room.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = roomService.create(true, new CreateRoomRequest("Room A", 4));

        assertThat(response.name()).isEqualTo("Room A");
        assertThat(response.capacity()).isEqualTo(4);
        assertThat(response.active()).isTrue();
    }

    @Test
    void rejectsCreationWithoutAdminRole() {
        assertThatThrownBy(() -> roomService.create(false, new CreateRoomRequest("Room A", 4)))
                .isInstanceOf(AdminAccessRequiredException.class);
    }

    @Test
    void rejectsDuplicateRoomName() {
        when(roomRepository.saveAndFlush(any(Room.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> roomService.create(true, new CreateRoomRequest("Room A", 4)))
                .isInstanceOf(RoomNameAlreadyExistsException.class);
    }

    @Test
    void deactivatingUnknownRoomThrowsNotFound() {
        UUID roomId = UUID.randomUUID();
        when(roomRepository.findById(roomId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> roomService.deactivate(true, roomId))
                .isInstanceOf(RoomNotFoundException.class);
    }

    @Test
    void rejectsDeactivationWithoutAdminRole() {
        UUID roomId = UUID.randomUUID();

        assertThatThrownBy(() -> roomService.deactivate(false, roomId))
                .isInstanceOf(AdminAccessRequiredException.class);
    }
}
