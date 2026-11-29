package com.campusdual.cd2026mnd1g1.api.dto;

/**
 * Datos de pelaje y conducta autorizados para preparar un servicio de peluquería.
 */
public record GroomerDogGroomingProfileDto(
        String dogName,
        String coatType,
        String notes,
        String temperament
) {
}
