package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.TutorReservationDto;
import com.campusdual.cd2026mnd1g1.api.service.TutorPortalService;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/**
 * Consultas de solo lectura de reservas de los perros del tutor autenticado.
 */
@Validated
@RestController
@RequestMapping("/api/tutor/reservas")
public class TutorReservationController {

    private final TutorPortalService tutorPortalService;

    public TutorReservationController(TutorPortalService tutorPortalService) {
        this.tutorPortalService = tutorPortalService;
    }

    /**
     * Lista las reservas de los perros propios del tutor autenticado.
     *
     * @param principal identidad autenticada
     * @return reservas ordenadas por fecha ascendente
     */
    @GetMapping
    @PreAuthorize("hasRole('TUTOR')")
    public ResponseEntity<List<TutorReservationDto>> getMyReservations(Principal principal) {
        return ResponseEntity.ok(this.tutorPortalService.findMyReservations(principal.getName()));
    }

    /**
     * Recupera una reserva solo si pertenece a un perro del tutor autenticado.
     *
     * @param id identificador de la reserva
     * @param principal identidad autenticada
     * @return campos mínimos de la reserva
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('TUTOR')")
    public ResponseEntity<TutorReservationDto> getMyReservation(
            @PathVariable @Min(0) Long id,
            Principal principal
    ) {
        return ResponseEntity.ok(this.tutorPortalService.findMyReservation(id, principal.getName()));
    }
}
