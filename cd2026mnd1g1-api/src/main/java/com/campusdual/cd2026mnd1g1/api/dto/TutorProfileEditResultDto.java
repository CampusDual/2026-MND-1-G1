package com.campusdual.cd2026mnd1g1.api.dto;

/**
 * Perfil actualizado junto con su etiqueta de concurrencia.
 */
public record TutorProfileEditResultDto(TutorProfileDto profile, String etag) {
}
