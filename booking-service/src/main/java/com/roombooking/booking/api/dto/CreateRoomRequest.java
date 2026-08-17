package com.roombooking.booking.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreateRoomRequest(

        @NotBlank
        String name,

        @Positive
        int capacity) {
}
