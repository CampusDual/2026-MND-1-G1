package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Datos permitidos para el detalle de una solicitud de la guardería cliente.
 */
public record ClientGroomingRequestDetailDto(
        Long id,
        LocalDateTime createdAt,
        String dogName,
        List<String> serviceNames,
        LocalDate requestedDate,
        LocalTime requestedTime,
        String notes,
        GroomingRequestStatusDto status,
        List<ClientGroomingAppointmentDto> appointments
) {
}
