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
        Long dogId,
        String dogName,
        List<String> serviceNames,
        List<ClientGroomingServicePriceDto> servicePrices,
        GroomingRequestStatusDto resultStatus,
        boolean read,
        GroomingAppointmentLocationDto location,
        List<ClientGroomingAppointmentDto> appointments
) {
}
