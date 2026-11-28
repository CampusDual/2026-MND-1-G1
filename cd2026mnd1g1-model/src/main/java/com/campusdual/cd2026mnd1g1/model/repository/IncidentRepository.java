package com.campusdual.cd2026mnd1g1.model.repository;

import com.campusdual.cd2026mnd1g1.model.entity.IncidentEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IncidentRepository extends JpaRepository<IncidentEntity, Long> {

    List<IncidentEntity> findByReservation_IdOrderByOccurredAtDescIdDesc(Long reservationId);

    @Query("""
            SELECT incident FROM IncidentEntity incident
            JOIN FETCH incident.reservation reservation
            JOIN FETCH reservation.dog dog
            WHERE dog.tutor.id = :tutorId
              AND dog.center.id = :centerId
              AND dog.tutor.center.id = :centerId
            ORDER BY incident.occurredAt DESC, incident.id DESC
            """)
    List<IncidentEntity> findTutorReservationIncidents(
            @Param("tutorId") Long tutorId,
            @Param("centerId") Long centerId
    );

    @Query("""
            SELECT incident FROM IncidentEntity incident
            JOIN FETCH incident.appointment appointment
            JOIN FETCH appointment.dog dog
            WHERE incident.reservation IS NULL
              AND dog.tutor.id = :tutorId
              AND dog.center.id = :centerId
              AND dog.tutor.center.id = :centerId
            ORDER BY incident.occurredAt DESC, incident.id DESC
            """)
    List<IncidentEntity> findTutorAppointmentIncidents(
            @Param("tutorId") Long tutorId,
            @Param("centerId") Long centerId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT incident FROM IncidentEntity incident WHERE incident.id = :incidentId")
    Optional<IncidentEntity> findByIdForUpdate(@Param("incidentId") Long incidentId);
}
