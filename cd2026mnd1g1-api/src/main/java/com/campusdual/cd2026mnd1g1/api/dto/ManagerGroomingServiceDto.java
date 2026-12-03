package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Datos permitidos de una cita de peluquería y su finalización.
 */
public record ManagerGroomingServiceDto(
        Long appointmentId,
        Long dogId,
        String dogName,
        Long groomerId,
        String groomerName,
        LocalDate date,
        LocalTime time,
        Integer durationMinutes,
        List<String> serviceNames,
        String location,
        String status,
        String origin,
        LocalDateTime completedAt,
        String observations
) {
}
