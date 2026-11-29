package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Datos permitidos para una solicitud del listado de la guardería cliente.
 */
public record ClientGroomingRequestDto(
        Long id,
        LocalDateTime createdAt,
        String dogName,
        List<String> serviceNames,
        GroomingRequestStatusDto status,
        boolean appointmentCreated
) {
}
