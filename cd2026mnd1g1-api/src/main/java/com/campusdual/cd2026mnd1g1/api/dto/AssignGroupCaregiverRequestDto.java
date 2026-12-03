package com.campusdual.cd2026mnd1g1.api.dto;

/**
 * Cuidador que se asignará al grupo; nulo solicita desasignarlo.
 */
public record AssignGroupCaregiverRequestDto(Long caregiverId) {
}
