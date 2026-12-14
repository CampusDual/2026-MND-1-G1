package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.ManagerIncidentSummaryDto;
import com.campusdual.cd2026mnd1g1.api.service.ManagerIncidentSummaryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

/**
 * Expone el resumen diario de incidencias del centro del gerente.
 */
@RestController
@RequestMapping("/api/gerente/incidencias")
@PreAuthorize("hasRole('GERENTE')")
public class ManagerIncidentSummaryController {

    private final ManagerIncidentSummaryService incidentSummaryService;

    public ManagerIncidentSummaryController(ManagerIncidentSummaryService incidentSummaryService) {
        this.incidentSummaryService = incidentSummaryService;
    }

    /**
     * Consulta las incidencias de hoy agrupadas por gravedad.
     *
     * @param principal identidad autenticada
     * @return recuento del día para el centro propio
     */
    @GetMapping("/hoy")
    public ManagerIncidentSummaryDto getTodaySummary(Principal principal) {
        return this.incidentSummaryService.findTodaySummary(principal.getName());
    }
}
