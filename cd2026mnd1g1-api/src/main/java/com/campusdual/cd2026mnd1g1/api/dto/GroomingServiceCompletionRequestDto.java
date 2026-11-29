package com.campusdual.cd2026mnd1g1.api.dto;

import jakarta.validation.constraints.Size;

/**
 * Datos permitidos para registrar y finalizar una cita de peluquería.
 */
public record GroomingServiceCompletionRequestDto(
        @Size(max = 2000, message = "Las observaciones no pueden superar 2000 caracteres")
        String observations
) {
}
