package com.campusdual.cd2026mnd1g1.model.repository;

import com.campusdual.cd2026mnd1g1.model.entity.GroomingServiceRecordEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface GroomingServiceRecordRepository extends JpaRepository<GroomingServiceRecordEntity, Long> {

    @EntityGraph(attributePaths = {"appointment", "appointment.services"})
    @Query("""
            SELECT record FROM GroomingServiceRecordEntity record
            JOIN record.appointment appointment
            JOIN appointment.groomer groomer
            JOIN appointment.dog dog
            LEFT JOIN appointment.request request
            WHERE appointment.dog.id = :dogId
              AND appointment.id <> :appointmentId
              AND appointment.startAt < :currentStartAt
              AND appointment.status =
                  com.campusdual.cd2026mnd1g1.model.entity.GroomingAppointmentStatus.COMPLETADA
              AND groomer.center.id = :centerId
              AND (
                  (dog.center.type =
                      com.campusdual.cd2026mnd1g1.model.entity.CenterType.PROPIA
                      AND dog.center.id = :centerId)
                  OR (
                      dog.center.type =
                          com.campusdual.cd2026mnd1g1.model.entity.CenterType.CLIENTE
                      AND request.dog.id = dog.id
                      AND request.customerCenter.id = dog.center.id
                      AND EXISTS (
                          SELECT requestedService.id FROM GroomingServiceEntity requestedService
                          WHERE requestedService MEMBER OF request.services
                            AND requestedService.center.id = :centerId
                      )
                      AND NOT EXISTS (
                          SELECT otherRequestService.id FROM GroomingServiceEntity otherRequestService
                          WHERE otherRequestService MEMBER OF request.services
                            AND otherRequestService.center.id <> :centerId
                      )
                  )
              )
              AND record.observations IS NOT NULL
              AND TRIM(record.observations) <> ''
              AND EXISTS (
                  SELECT service.id FROM GroomingServiceEntity service
                  WHERE service MEMBER OF appointment.services
                    AND service.center.id = :centerId
              )
              AND NOT EXISTS (
                  SELECT otherService.id FROM GroomingServiceEntity otherService
                  WHERE otherService MEMBER OF appointment.services
                    AND otherService.center.id <> :centerId
              )
            ORDER BY appointment.startAt DESC, appointment.id DESC
            """)
    List<GroomingServiceRecordEntity> findPreviousObservations(
            @Param("dogId") Long dogId,
            @Param("appointmentId") Long appointmentId,
            @Param("currentStartAt") LocalDateTime currentStartAt,
            @Param("centerId") Long centerId
    );

    Optional<GroomingServiceRecordEntity> findByAppointment_Id(Long appointmentId);

    List<GroomingServiceRecordEntity> findAllByAppointment_IdIn(Collection<Long> appointmentIds);
}
