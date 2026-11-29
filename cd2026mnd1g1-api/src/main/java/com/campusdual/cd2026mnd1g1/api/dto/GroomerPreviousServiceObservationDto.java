package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Observación de un servicio anterior finalizado del mismo perro.
 */
public record GroomerPreviousServiceObservationDto(
        Long appointmentId,
        List<String> serviceNames,
        LocalDate date,
        String observations
) {
}
