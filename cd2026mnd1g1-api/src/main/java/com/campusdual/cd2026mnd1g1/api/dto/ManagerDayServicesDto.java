package com.campusdual.cd2026mnd1g1.api.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Servicios de guardería y peluquería del centro para un día.
 */
public record ManagerDayServicesDto(
        LocalDate date,
        List<ManagerDaycareServiceDto> daycareServices,
        List<ManagerGroomingServiceDto> groomingServices
) {
}
