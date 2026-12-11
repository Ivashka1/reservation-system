package app.reservation_system.repository;

import app.reservation_system.entity.ReservationEntity;
import app.reservation_system.model.ReservationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<ReservationEntity, Long> {
    @Query("""
            select case when count(r) > 0 then true else false end
            from ReservationEntity r
            where r.roomId = :roomId
              and r.status = :status
              and r.startDate < :requestedEnd
              and r.endDate > :requestedStart
            """)
    boolean hasOverlappingReservation(
            @Param("roomId") Long roomId,
            @Param("status") ReservationStatus status,
            @Param("requestedStart") LocalDate requestedStart,
            @Param("requestedEnd") LocalDate requestedEnd
    );

    @Modifying
    @Query("""
        update ReservationEntity r
        set r.status = :status
        where r.id = :id
        """)
    void setStatus(
            @Param("id") Long id,
            @Param("status") ReservationStatus reservationStatus
    );

    @Query("""
    SELECT r from ReservationEntity r
        WHERE (:roomId IS NULL OR r.roomId = :roomId)
        AND (:userId IS NULL OR r.userId = :userId)
    """)
    List<ReservationEntity> searchAllByFilters(
        @Param("roomId") Long roomId,
        @Param("userId") Long userId,
        Pageable pageable
    );
}
