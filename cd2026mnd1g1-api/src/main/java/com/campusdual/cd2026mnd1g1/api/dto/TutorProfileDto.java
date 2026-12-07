package com.campusdual.cd2026mnd1g1.api.dto;

/**
 * Datos personales de consulta y los campos no editables del tutor.
 */
public record TutorProfileDto(
        Long id,
        String firstName,
        String lastName,
        String nationalId,
        String phone,
        String email,
        String centerName
) {
}
