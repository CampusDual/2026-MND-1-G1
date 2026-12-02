package com.campusdual.cd2026mnd1g1.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/**
 * Límite positivo permitido para actualizar el aforo de un grupo.
 */
public record UpdateManagerGroupCapacityRequestDto(
        @NotNull
        @Positive
        @Digits(integer = 10, fraction = 0)
        @DecimalMax("2147483647")
        BigDecimal capacityMax
) {
}
