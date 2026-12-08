package app.reservation_system.service;

import app.reservation_system.model.Reservation;
import app.reservation_system.model.ReservationStatus;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ReservationService {

    private final Map<Long, Reservation> reservations;
    private final AtomicLong idCounter;

    public ReservationService() {
        this.reservations = new HashMap<>();
        this.idCounter = new AtomicLong();
    }

    public synchronized Reservation updateReservation(Long id, Reservation reservationToUpdate) {
        if (!reservations.containsKey(id)) {
            throw new NoSuchElementException("Element with id %d doesn't exist %n".formatted(id));
        }

        Reservation reservation = reservations.get(id);

        if (reservation.status() != ReservationStatus.PENDING) {
            throw new IllegalArgumentException("Cannot modify reservation with id %d".formatted(id));
        }

        var updatedReservation = new Reservation(
                reservation.id(),
                reservationToUpdate.userId(),
                reservationToUpdate.roomId(),
                reservationToUpdate.startDate(),
                reservationToUpdate.endDate(),
                ReservationStatus.PENDING
        );

        reservations.put(reservation.id(), updatedReservation);

        return updatedReservation;
    }

    public synchronized void deleteReservation(Long id) {
        if (!reservations.containsKey(id)) {
            throw new NoSuchElementException("Element with id %d doesn't exist %n".formatted(id));
        }

        reservations.remove(id);
    }

    public synchronized Reservation getReservationById(Long id) {
        Reservation reservation = reservations.get(id);
        if (reservation == null) {
            throw new NoSuchElementException("Element with such id wasn't found");
        }

        return reservation;
    }

    public synchronized List<Reservation> findAllReservations() {
        return reservations.values().stream().toList();
    }

    public synchronized Reservation createReservation(Reservation reservationToCreate) {
        if (reservationToCreate.id() != null) {
            throw new IllegalArgumentException("Id should be empty");
        }

        if (reservationToCreate.status() != null) {
            throw new IllegalArgumentException("Status should be empty");
        }

        var newReservation = new Reservation(
                idCounter.incrementAndGet(),
                reservationToCreate.userId(),
                reservationToCreate.roomId(),
                reservationToCreate.startDate(),
                reservationToCreate.endDate(),
                ReservationStatus.PENDING
        );

        reservations.put(newReservation.id(), newReservation);

        return newReservation;
    }

    public synchronized Reservation approveReservation(Long id) {
        if (!reservations.containsKey(id)) {
            throw new NoSuchElementException("Element with such id wasn't found");
        }

        var reservation = reservations.get(id);

        if (reservation.status() != ReservationStatus.PENDING) {
            throw new IllegalArgumentException("Cannot approve reservation. status=%s".formatted(reservation.status()));
        }

        boolean hasConflict = hasReservationConflict(reservation);

        if (hasConflict) {
            throw new IllegalStateException("Cannot approve reservation because of conflict");
        }

        var approvedReservation = new Reservation(
                reservation.id(),
                reservation.userId(),
                reservation.roomId(),
                reservation.startDate(),
                reservation.endDate(),
                ReservationStatus.APPROVED
        );


        reservations.put(approvedReservation.id(), approvedReservation);

        return approvedReservation;
    }

    private boolean hasReservationConflict(Reservation reservation) {
        return reservations.values().stream()
                .filter(existing -> existing.status() == ReservationStatus.APPROVED)
                .filter(existing -> Objects.equals(existing.roomId(), reservation.roomId()))
                .anyMatch(existing -> reservation.startDate().isBefore(existing.endDate())
                        && existing.startDate().isBefore(reservation.endDate()));
    }
}
