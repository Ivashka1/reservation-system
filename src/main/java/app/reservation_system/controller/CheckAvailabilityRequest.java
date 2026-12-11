package app.reservation_system.controller;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CheckAvailabilityRequest(
        @NotNull
        Long roomId,
        @NotNull
        Long userId,
        @NotNull
        LocalDate startDate,
        @NotNull
        LocalDate endDate
) {
}
