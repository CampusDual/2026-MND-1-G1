package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Datos permitidos para una solicitud del listado de la guardería cliente.
 */
public record ClientGroomingRequestDto(
        Long id,
        LocalDateTime createdAt,
        Long dogId,
        String dogName,
        List<String> serviceNames,
        List<ClientGroomingServicePriceDto> servicePrices,
        GroomingRequestStatusDto status,
        boolean appointmentCreated,
        GroomingAppointmentLocationDto location
) {
}
