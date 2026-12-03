package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalTime;

/**
 * Franja bloqueada que afecta a la jornada consultada.
 */
public record ManagerBlockedActivityDto(
        Long id,
        String reason,
        LocalTime startTime,
        LocalTime endTime
) {
}
