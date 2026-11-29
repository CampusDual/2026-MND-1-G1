package com.campusdual.cd2026mnd1g1.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos admitidos para solicitar una cita de peluquería desde una guardería cliente.
 */
public record CreateClientGroomingRequestDto(
        @NotNull @Min(1) Long serviceId,
        @NotNull @Min(1) Long dogId,
        @NotNull LocalDate date,
        LocalTime time,
        @Size(max = 2000) String notes
) {
}
