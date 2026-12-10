package app.reservation_system.service;

import app.reservation_system.controller.ReservationController;
import app.reservation_system.entity.ReservationEntity;
import app.reservation_system.model.Reservation;
import app.reservation_system.model.ReservationStatus;
import app.reservation_system.repository.ReservationRepository;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;


@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final ReservationRepository repository;

    public ReservationService(ReservationRepository repository) {
        this.repository = repository;
    }

    public synchronized List<Reservation> findAllReservations() {
        List<ReservationEntity> allReservationEntities = repository.findAll();

        return allReservationEntities.stream()
                .map(this::toDomainReservation).toList();
    }

    public synchronized Reservation getReservationById(Long id) {
        ReservationEntity reservationEntity = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Element with such id wasn't found"));

        return toDomainReservation(reservationEntity);
    }

    public synchronized Reservation createReservation(Reservation reservationToCreate) {
        if (reservationToCreate.id() != null) {
            throw new IllegalArgumentException("Id should be empty");
        }

        if (reservationToCreate.status() != null) {
            throw new IllegalArgumentException("Status should be empty");
        }

        var entityToSave = new ReservationEntity(
                null,
                reservationToCreate.userId(),
                reservationToCreate.roomId(),
                reservationToCreate.startDate(),
                reservationToCreate.endDate(),
                ReservationStatus.PENDING
        );

        ReservationEntity savedEntity = repository.save(entityToSave);

        return toDomainReservation(savedEntity);
    }

    public synchronized Reservation updateReservation(Long id, Reservation reservationToUpdate) {
        ReservationEntity reservationEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Entity with id %d doesn't exist %n".formatted(id)));

        if (reservationEntity.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalArgumentException("Cannot modify reservation with id %d".formatted(id));
        }

        var updatedReservation = new ReservationEntity(
                reservationEntity.getId(),
                reservationToUpdate.userId(),
                reservationToUpdate.roomId(),
                reservationToUpdate.startDate(),
                reservationToUpdate.endDate(),
                ReservationStatus.PENDING
        );

        ReservationEntity savedEntity = repository.save(updatedReservation);

        return toDomainReservation(savedEntity);
    }

    public synchronized void cancelReservation(Long id) {
        if (!repository.existsById(id)) {
            throw new NoSuchElementException("Element with id %d doesn't exist %n".formatted(id));
        }

        repository.setStatus(id, ReservationStatus.CANCELLED);

        log.info("Successfully cancelled reservation: id={}", id);
    }

    public synchronized Reservation approveReservation(Long id) {
        ReservationEntity reservationEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Entity with id %d doesn't exist %n".formatted(id)));

        if (reservationEntity.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalArgumentException("Cannot approve reservation. status=%s"
                    .formatted(reservationEntity.getStatus()));
        }

        boolean hasConflict = repository.hasOverlappingReservation(
                reservationEntity.getRoomId(),
                ReservationStatus.APPROVED,
                reservationEntity.getStartDate(),
                reservationEntity.getEndDate()
        );

        if (hasConflict) {
            throw new IllegalStateException("Cannot approve reservation because of conflict");
        }

        reservationEntity.setStatus(ReservationStatus.APPROVED);
        return toDomainReservation(repository.save(reservationEntity));
    }

    private Reservation toDomainReservation(ReservationEntity reservationEntity) {
        return new Reservation(
                reservationEntity.getId(),
                reservationEntity.getUserId(),
                reservationEntity.getRoomId(),
                reservationEntity.getStartDate(),
                reservationEntity.getEndDate(),
                reservationEntity.getStatus()
        );
    }
}
