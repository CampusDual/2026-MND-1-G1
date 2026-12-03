package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDate;

/**
 * Datos mínimos de una reserva propia visibles desde el portal del tutor.
 *
 * @param id identificador de la reserva
 * @param date fecha de la reserva
 * @param dogName nombre del perro
 * @param status estado persistido de la reserva
 */
public record TutorReservationDto(Long id, LocalDate date, String dogName, String status) {
}
