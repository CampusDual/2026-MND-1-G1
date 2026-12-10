package com.campusdual.cd2026mnd1g1.api.dto;

import java.math.BigDecimal;

/**
 * Servicio activo visible para una guardería cliente.
 */
public record ClientGroomingServiceDto(
        Long id,
        String name,
        Integer durationMinutes,
        BigDecimal price
) {
}
