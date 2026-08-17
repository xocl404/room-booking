package com.roombooking.booking.api.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateRoomRequest(

        @Size(min = 1, max = 255)
        String name,

        @Positive
        Integer capacity) {
}
