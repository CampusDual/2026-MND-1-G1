package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.TutorIncidentNoticeDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorNotificationDto;
import com.campusdual.cd2026mnd1g1.api.service.TutorPortalService;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/**
 * Consulta las novedades internas disponibles para el tutor autenticado.
 */
@Validated
@RestController
@RequestMapping("/api/tutor")
public class TutorNotificationController {

    private final TutorPortalService tutorPortalService;

    public TutorNotificationController(TutorPortalService tutorPortalService) {
        this.tutorPortalService = tutorPortalService;
    }

    /**
     * Lista resúmenes publicados y avisos de incidencia permitidos por el protocolo.
     *
     * @param principal identidad autenticada
     * @return novedades ordenadas por fecha descendente
     */
    @GetMapping("/notificaciones")
    @PreAuthorize("hasRole('TUTOR')")
    public ResponseEntity<List<TutorNotificationDto>> getMyNotifications(Principal principal) {
        return ResponseEntity.ok(this.tutorPortalService.findMyNotifications(principal.getName()));
    }

    /**
     * Consulta el detalle de una incidencia que puede notificarse al tutor.
     *
     * @param incidentId identificador de incidencia
     * @param principal identidad autenticada
     * @return contenido autorizado del aviso
     */
    @GetMapping("/avisos/incidencias/{incidentId}")
    @PreAuthorize("hasRole('TUTOR')")
    public ResponseEntity<TutorIncidentNoticeDetailDto> getMyIncidentNotice(
            @PathVariable @Min(0) Long incidentId,
            Principal principal
    ) {
        return ResponseEntity.ok(this.tutorPortalService.findMyIncidentNotice(
                incidentId,
                principal.getName()
        ));
    }

    /**
     * Registra de forma idempotente la lectura de un aviso propio.
     *
     * @param incidentId identificador de incidencia
     * @param principal identidad autenticada
     * @return respuesta sin contenido
     */
    @PostMapping("/avisos/incidencias/{incidentId}/lectura")
    @PreAuthorize("hasRole('TUTOR')")
    public ResponseEntity<Void> markMyIncidentNoticeAsRead(
            @PathVariable @Min(0) Long incidentId,
            Principal principal
    ) {
        this.tutorPortalService.markMyIncidentNoticeAsRead(incidentId, principal.getName());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
