package com.campusdual.cd2026mnd1g1.api.dto;

import java.math.BigDecimal;

/**
 * Precio informativo de un servicio visible para la guardería cliente.
 */
public record ClientGroomingServicePriceDto(
        String serviceName,
        BigDecimal price
) {
}
