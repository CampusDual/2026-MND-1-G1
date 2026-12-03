package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.ManagerDayServicesDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerDaycareServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerGroomingServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerProfessionalAgendaDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerProfessionalOptionDto;
import com.campusdual.cd2026mnd1g1.api.service.ManagerDailyOperationsService;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

/**
 * Endpoints de consulta de agendas y servicios para gerencia.
 */
@Validated
@RestController
@RequestMapping("/api/gerente")
@PreAuthorize("hasRole('GERENTE')")
public class ManagerDailyOperationsController {

    private final ManagerDailyOperationsService operationsService;

    public ManagerDailyOperationsController(ManagerDailyOperationsService operationsService) {
        this.operationsService = operationsService;
    }

    /**
     * Lista profesionales del centro con un filtro de rol opcional.
     *
     * @param role rol del profesional
     * @param principal identidad autenticada
     * @return profesionales disponibles
     */
    @GetMapping("/profesionales")
    public List<ManagerProfessionalOptionDto> getProfessionals(
            @RequestParam(required = false) @Size(max = 20) String role,
            Principal principal
    ) {
        return this.operationsService.findProfessionals(principal.getName(), role);
    }

    /**
     * Consulta la agenda de un profesional en una fecha.
     *
     * @param professionalId profesional solicitado
     * @param date fecha de agenda
     * @param principal identidad autenticada
     * @return agenda propia del centro
     */
    @GetMapping("/profesionales/{professionalId}/agenda")
    public ManagerProfessionalAgendaDto getAgenda(
            @PathVariable @Min(0) Long professionalId,
            @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Principal principal
    ) {
        return this.operationsService.findAgenda(principal.getName(), professionalId, date);
    }

    /**
     * Consulta los servicios de guardería y peluquería del día.
     *
     * @param date fecha consultada
     * @param principal identidad autenticada
     * @return servicios del centro
     */
    @GetMapping("/servicios-del-dia")
    public ManagerDayServicesDto getDayServices(
            @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Principal principal
    ) {
        return this.operationsService.findDayServices(principal.getName(), date);
    }

    /**
     * Consulta el detalle de una estancia de guardería del centro.
     *
     * @param reservationId reserva solicitada
     * @param principal identidad autenticada
     * @return servicio de guardería
     */
    @GetMapping("/servicios-del-dia/guarderia/{reservationId}")
    public ManagerDaycareServiceDto getDaycareService(
            @PathVariable @Min(0) Long reservationId,
            Principal principal
    ) {
        return this.operationsService.findDaycareService(principal.getName(), reservationId);
    }

    /**
     * Consulta el detalle de una cita de peluquería atendida por el centro.
     *
     * @param appointmentId cita solicitada
     * @param principal identidad autenticada
     * @return servicio de peluquería
     */
    @GetMapping("/servicios-del-dia/peluqueria/{appointmentId}")
    public ManagerGroomingServiceDto getGroomingService(
            @PathVariable @Min(0) Long appointmentId,
            Principal principal
    ) {
        return this.operationsService.findGroomingService(principal.getName(), appointmentId);
    }
}
