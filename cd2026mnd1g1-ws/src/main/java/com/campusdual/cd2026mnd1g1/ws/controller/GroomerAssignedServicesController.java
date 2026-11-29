package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.GroomerAssignedServiceDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomerAssignedServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomerDogGroomingProfileDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingServiceCompletionDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingServiceCompletionRequestDto;
import com.campusdual.cd2026mnd1g1.api.service.GroomerAssignedServicesService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

/**
 * Consulta y finalización de los servicios asignados al peluquero autenticado.
 */
@Validated
@RestController
@RequestMapping("/api/peluquero/servicios")
public class GroomerAssignedServicesController {

    private final GroomerAssignedServicesService assignedServicesService;

    public GroomerAssignedServicesController(GroomerAssignedServicesService assignedServicesService) {
        this.assignedServicesService = assignedServicesService;
    }

    /**
     * Lista servicios confirmados del peluquero para un día concreto.
     *
     * @param date día solicitado, o el día actual si se omite
     * @param principal usuario autenticado
     * @return servicios asignados ordenados por fecha y hora
     */
    @GetMapping
    @PreAuthorize("hasRole('PELUQUERO')")
    public ResponseEntity<List<GroomerAssignedServiceDto>> getAssignedServices(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Principal principal
    ) {
        return ResponseEntity.ok(this.assignedServicesService.findAssignedServices(
                date,
                principal.getName()
        ));
    }

    /**
     * Consulta un servicio confirmado asignado al peluquero autenticado.
     *
     * @param id identificador de la cita
     * @param principal usuario autenticado
     * @return detalle de la cita
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('PELUQUERO')")
    public ResponseEntity<GroomerAssignedServiceDetailDto> getAssignedService(
            @PathVariable @Min(0) Long id,
            Principal principal
    ) {
        return ResponseEntity.ok(this.assignedServicesService.findAssignedService(
                id,
                principal.getName()
        ));
    }

    /**
     * Consulta la ficha de pelaje y conducta del perro de un servicio propio confirmado.
     *
     * @param id identificador de la cita
     * @param principal usuario autenticado
     * @return campos de ficha permitidos para peluquería
     */
    @GetMapping("/{id}/ficha")
    @PreAuthorize("hasRole('PELUQUERO')")
    public ResponseEntity<GroomerDogGroomingProfileDto> getAssignedDogProfile(
            @PathVariable @Min(0) Long id,
            Principal principal
    ) {
        return ResponseEntity.ok(this.assignedServicesService.findAssignedDogProfile(
                id,
                principal.getName()
        ));
    }

    /**
     * Registra las observaciones opcionales y finaliza el servicio propio.
     *
     * @param id identificador de la cita
     * @param request observaciones del trabajo realizado
     * @param principal usuario autenticado
     * @return confirmación de finalización
     */
    @PostMapping("/{id}/finalizacion")
    @PreAuthorize("hasRole('PELUQUERO')")
    public ResponseEntity<GroomingServiceCompletionDto> completeAssignedService(
            @PathVariable @Min(0) Long id,
            @Valid @RequestBody GroomingServiceCompletionRequestDto request,
            Principal principal
    ) {
        return ResponseEntity.ok(this.assignedServicesService.completeAssignedService(
                id,
                request,
                principal.getName()
        ));
    }
}
