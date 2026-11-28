package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDateTime;

/**
 * Detalle de una incidencia que el protocolo comunica al tutor.
 */
public record TutorIncidentNoticeDetailDto(
        long id,
        long dogId,
        String dogName,
        LocalDateTime occurredAt,
        IncidentSeverityDto severity,
        String description,
        boolean read
) {
}
