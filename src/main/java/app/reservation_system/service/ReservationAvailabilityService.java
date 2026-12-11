package app.reservation_system.service;

import app.reservation_system.repository.ReservationRepository;
import org.springframework.stereotype.Service;

@Service
public class ReservationAvailabilityService {
    private final ReservationRepository reservationRepository;



    public ReservationAvailabilityService(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }
}
