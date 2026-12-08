package com.campusdual.cd2026mnd1g1.api.dto;

/**
 * Servicio activo disponible para seleccionar al crear una cita.
 */
public record GroomingServiceOptionDto(
        Long id,
        String name,
        Integer durationMinutes
) {
}
