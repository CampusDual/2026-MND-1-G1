package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos de planificación de una cita enlazada que puede consultar la guardería cliente.
 */
public record ClientGroomingAppointmentDto(
        LocalDate date,
        LocalTime time,
        GroomingAppointmentStatusDto status,
        GroomingAppointmentLocationDto location
) {
}
