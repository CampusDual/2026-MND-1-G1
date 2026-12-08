package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Detalle de un servicio asignado al peluquero autenticado.
 */
public record GroomerAssignedServiceDetailDto(
        Long id,
        Long dogId,
        String dogName,
        String tutorName,
        String customerCenterName,
        List<String> serviceNames,
        LocalDate date,
        LocalTime time,
        Integer durationMinutes,
        GroomingAppointmentLocationDto location,
        GroomingAppointmentStatusDto status,
        GroomingRequestOriginDto origin,
        String notes,
        String completionObservations,
        LocalDateTime completedAt,
        List<GroomerPreviousServiceObservationDto> previousObservations
) {
}
