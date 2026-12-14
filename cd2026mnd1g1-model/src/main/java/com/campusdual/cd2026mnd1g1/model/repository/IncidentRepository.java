package com.campusdual.cd2026mnd1g1.model.repository;

import com.campusdual.cd2026mnd1g1.model.entity.IncidentEntity;
import com.campusdual.cd2026mnd1g1.model.entity.IncidentSeverity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface IncidentRepository extends JpaRepository<IncidentEntity, Long> {

    List<IncidentEntity> findByReservation_IdOrderByOccurredAtDescIdDesc(Long reservationId);

    @Query("""
            SELECT incident.severity AS severity, COUNT(DISTINCT incident.id) AS incidentCount
            FROM IncidentEntity incident
            LEFT JOIN incident.reservation reservation
            LEFT JOIN reservation.group daycareGroup
            LEFT JOIN incident.appointment appointment
            LEFT JOIN appointment.services groomingService
            WHERE incident.occurredAt >= :from
              AND incident.occurredAt < :to
              AND (
                  (incident.appointmentId IS NULL
                   AND reservation.id IS NOT NULL
                   AND daycareGroup.center.id = :centerId)
                  OR (incident.appointmentId IS NOT NULL AND groomingService.center.id = :centerId)
              )
            GROUP BY incident.severity
            """)
    List<IncidentSeverityCount> findTodayCountsBySeverityForCenter(
            @Param("centerId") Long centerId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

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

    interface IncidentSeverityCount {
        IncidentSeverity getSeverity();

        Long getIncidentCount();
    }
}
