package com.campusdual.cd2026mnd1g1.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos de agenda para crear una cita desde una solicitud B2B.
 */
public record CreateGroomingAppointmentFromRequestDto(
        @NotNull LocalDate date,
        @NotNull LocalTime time,
        @Size(max = 2000) String notes
) {
}
