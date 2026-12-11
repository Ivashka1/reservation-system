package app.reservation_system.service;

import app.reservation_system.entity.ReservationEntity;
import app.reservation_system.mapper.ReservationMapper;
import app.reservation_system.model.Reservation;
import app.reservation_system.model.ReservationSearchFilter;
import app.reservation_system.model.ReservationStatus;
import app.reservation_system.repository.ReservationRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;


@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final ReservationRepository repository;
    private final ReservationMapper reservationMapper;

    public ReservationService(ReservationRepository repository, ReservationMapper reservationMapper) {
        this.repository = repository;
        this.reservationMapper = reservationMapper;
    }

    public synchronized List<Reservation> searchAllByFilter(
            ReservationSearchFilter filter
    ) {
        int pageSize = filter.pageSize() != null
                ? filter.pageSize() : 10;

        int pageNumber = filter.pageNumber() != null
                ? filter.pageNumber() : 10;

        var pageable = Pageable.ofSize(pageSize).withPage(pageNumber);

        List<ReservationEntity> allReservationEntities = repository.searchAllByFilters(
                filter.roomId(),
                filter.userId(),
                pageable
                );

        return allReservationEntities.stream()
                .map(reservationMapper::toDomain).toList();
    }

    public synchronized Reservation getReservationById(Long id) {
        ReservationEntity reservationEntity = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Element with such id wasn't found"));

        return reservationMapper.toDomain(reservationEntity);
    }

    public synchronized Reservation createReservation(Reservation reservationToCreate) {

        if (reservationToCreate.status() != null) {
            throw new IllegalArgumentException("Status should be empty");
        }

        if (!reservationToCreate.endDate().isAfter(reservationToCreate.startDate())) {
            throw new IllegalArgumentException("Starting date must be 1 day before the end date");
        }

        var entityToSave = reservationMapper.toEntity(reservationToCreate);
        entityToSave.setId(null);
        entityToSave.setStatus(ReservationStatus.PENDING);

        ReservationEntity savedEntity = repository.save(entityToSave);

        return reservationMapper.toDomain(savedEntity);
    }

    public synchronized Reservation updateReservation(Long id, Reservation reservationToUpdate) {
        ReservationEntity reservationEntity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Entity with id %d doesn't exist %n".formatted(id)));

        if (reservationEntity.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalArgumentException("Cannot modify reservation with id %d".formatted(id));
        }

        if (!reservationToUpdate.endDate().isAfter(reservationToUpdate.startDate())) {
            throw new IllegalArgumentException("Starting date must be 1 day before the end date");
        }

        var updatedReservation = reservationMapper.toEntity(reservationToUpdate);
        updatedReservation.setId(reservationEntity.getId());
        updatedReservation.setStatus(ReservationStatus.PENDING);

        ReservationEntity savedEntity = repository.save(updatedReservation);

        return reservationMapper.toDomain(savedEntity);
    }

    @Transactional
    public synchronized void cancelReservation(Long id) {

        var reservationEntity = repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Element with id %d doesn't exist %n".formatted(id)));

        if (reservationEntity.getStatus().equals(ReservationStatus.APPROVED) ||
                reservationEntity.getStatus().equals(ReservationStatus.CANCELLED)) {
            throw new IllegalStateException("Cannot cancel reservation because of status=" + reservationEntity.getStatus());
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
        return reservationMapper.toDomain(repository.save(reservationEntity));
    }
}
