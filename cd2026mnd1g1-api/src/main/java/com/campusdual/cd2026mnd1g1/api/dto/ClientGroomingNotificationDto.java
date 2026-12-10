package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Datos permitidos para una notificación B2B del listado.
 */
public record ClientGroomingNotificationDto(
        Long id,
        LocalDateTime occurredAt,
        ClientGroomingNotificationTypeDto type,
        Long dogId,
        String dogName,
        List<String> serviceNames,
        List<ClientGroomingServicePriceDto> servicePrices,
        boolean read,
        GroomingAppointmentLocationDto location
) {
}
