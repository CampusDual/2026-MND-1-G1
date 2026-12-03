package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDateTime;

/**
 * Cuidado registrado para una reserva en el día consultado.
 */
public record ManagerCareEventDto(
        String type,
        LocalDateTime occurredAt
) {
}
