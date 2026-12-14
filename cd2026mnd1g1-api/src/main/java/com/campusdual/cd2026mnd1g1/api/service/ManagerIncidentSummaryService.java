package com.campusdual.cd2026mnd1g1.api.service;

import com.campusdual.cd2026mnd1g1.api.dto.ManagerIncidentSummaryDto;

public interface ManagerIncidentSummaryService {

    /**
     * Cuenta las incidencias de hoy por gravedad para el centro del gerente.
     *
     * @param username identidad autenticada
     * @return resumen de incidencias del día en Europe/Madrid
     */
    ManagerIncidentSummaryDto findTodaySummary(String username);
}
