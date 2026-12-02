package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Detalle autorizado de un aviso B2B y de la cita ligada, si existe.
 */
public record ClientGroomingNotificationDetailDto(
        Long id,
        Long requestId,
        LocalDateTime occurredAt,
        ClientGroomingNotificationTypeDto type,
        String dogName,
        List<String> serviceNames,
        GroomingRequestStatusDto resultStatus,
        boolean read,
        List<ClientGroomingAppointmentDto> appointments
) {
}
