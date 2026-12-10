package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Datos permitidos para consultar una cita B2B confirmada o finalizada.
 */
public record ClientGroomingTrackedServiceDto(
        Long id,
        Long dogId,
        String dogName,
        List<String> serviceNames,
        LocalDateTime scheduledAt,
        LocalDateTime completedAt,
        GroomingAppointmentLocationDto location,
        GroomingAppointmentStatusDto status
) {
}
