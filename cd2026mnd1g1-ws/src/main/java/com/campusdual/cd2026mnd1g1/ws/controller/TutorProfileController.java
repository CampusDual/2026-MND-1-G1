package com.campusdual.cd2026mnd1g1.ws.controller;

import com.campusdual.cd2026mnd1g1.api.dto.TutorProfileEditResultDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorProfileDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorProfileUpdateRequestDto;
import com.campusdual.cd2026mnd1g1.api.service.TutorPortalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@Validated
@RestController
@RequestMapping("/api/tutor/mis-datos")
@PreAuthorize("hasRole('TUTOR')")
public class TutorProfileController {

    private final TutorPortalService tutorPortalService;

    public TutorProfileController(TutorPortalService tutorPortalService) {
        this.tutorPortalService = tutorPortalService;
    }

    /**
     * Consulta los datos personales de la ficha vinculada al tutor autenticado.
     *
     * @param principal identidad autenticada
     * @return perfil y versión actual
     */
    @GetMapping
    public ResponseEntity<TutorProfileDto> getMyProfile(Principal principal) {
        TutorProfileEditResultDto result =
                this.tutorPortalService.findMyProfile(principal.getName());
        return ResponseEntity.ok().eTag(result.etag()).body(result.profile());
    }

    /**
     * Actualiza únicamente nombre, apellidos y teléfono del tutor autenticado.
     *
     * @param request datos personales editables
     * @param ifMatch versión consultada previamente
     * @param principal identidad autenticada
     * @return perfil actualizado y nueva versión
     */
    @PutMapping
    public ResponseEntity<TutorProfileDto> updateMyProfile(
            @Valid @RequestBody TutorProfileUpdateRequestDto request,
            @RequestHeader(HttpHeaders.IF_MATCH) String ifMatch,
            Principal principal
    ) {
        TutorProfileEditResultDto result = this.tutorPortalService.updateMyProfile(
                request,
                ifMatch,
                principal.getName()
        );
        return ResponseEntity.ok().eTag(result.etag()).body(result.profile());
    }
}
