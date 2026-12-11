package app.reservation_system.controller;

import app.reservation_system.model.AvailabilityStatus;

public record CheckAvailabilityResponse(
        String message,
        AvailabilityStatus status
) {
}
