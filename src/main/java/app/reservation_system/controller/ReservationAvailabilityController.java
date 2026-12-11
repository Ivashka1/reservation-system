package app.reservation_system.controller;

import app.reservation_system.model.AvailabilityStatus;
import app.reservation_system.service.ReservationAvailabilityService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.micrometer.observation.autoconfigure.ObservationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reservation/availability")
public class ReservationAvailabilityController {

    private final ReservationAvailabilityService service;

    private static final Logger log = LoggerFactory.getLogger(ReservationAvailabilityController.class);


    public ReservationAvailabilityController(ReservationAvailabilityService reservationAvailabilityService) {
        this.service = reservationAvailabilityService;
    }

    @PostMapping("/check")
    public ResponseEntity<CheckAvailabilityResponse> checkAvailability(
            @Valid CheckAvailabilityRequest request
    ) {
        log.info("Check availability request={}", request);

        return ResponseEntity.status(HttpStatus.OK)
                .body(new CheckAvailabilityResponse("available", AvailabilityStatus.AVAILABLE));
    }
}
