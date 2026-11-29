package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Confirmación de una cita de peluquería finalizada.
 */
public record GroomingServiceCompletionDto(
        Long appointmentId,
        String dogName,
        List<String> serviceNames,
        LocalDateTime completedAt,
        String observations,
        GroomingAppointmentStatusDto status
) {
}
