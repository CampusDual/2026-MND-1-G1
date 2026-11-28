package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDateTime;

/**
 * Elemento del listado unificado de novedades del tutor.
 */
public record TutorNotificationDto(
        TutorNotificationTypeDto type,
        long itemId,
        long dogId,
        String dogName,
        LocalDateTime occurredAt,
        boolean read,
        IncidentSeverityDto severity
) {
}
