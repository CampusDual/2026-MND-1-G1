package com.campusdual.cd2026mnd1g1.api.service;

import com.campusdual.cd2026mnd1g1.api.dto.ManagerDayServicesDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerProfessionalAgendaDto;
import com.campusdual.cd2026mnd1g1.api.dto.ManagerProfessionalOptionDto;

import java.time.LocalDate;
import java.util.List;

/**
 * Consulta de solo lectura de agendas y servicios diarios para gerencia.
 */
public interface ManagerDailyOperationsService {

    /**
     * Lista profesionales activos del centro autenticado.
     *
     * @param username identidad autenticada
     * @param role filtro opcional por rol
     * @return profesionales propios
     */
    List<ManagerProfessionalOptionDto> findProfessionals(String username, String role);

    /**
     * Consulta la agenda de un profesional en una fecha.
     *
     * @param username identidad autenticada
     * @param professionalId profesional solicitado
     * @param date fecha consultada
     * @return agenda del profesional
     */
    ManagerProfessionalAgendaDto findAgenda(String username, Long professionalId, LocalDate date);

    /**
     * Consulta servicios de guardería y peluquería del día.
     *
     * @param username identidad autenticada
     * @param date fecha consultada
     * @return servicios del centro
     */
    ManagerDayServicesDto findDayServices(String username, LocalDate date);

    /**
     * Consulta el detalle de una estancia de guardería propia.
     *
     * @param username identidad autenticada
     * @param reservationId reserva solicitada
     * @return detalle operativo permitido
     */
    com.campusdual.cd2026mnd1g1.api.dto.ManagerDaycareServiceDto findDaycareService(
            String username,
            Long reservationId
    );

    /**
     * Consulta el detalle de una cita de peluquería atendida por el centro.
     *
     * @param username identidad autenticada
     * @param appointmentId cita solicitada
     * @return detalle operativo permitido
     */
    com.campusdual.cd2026mnd1g1.api.dto.ManagerGroomingServiceDto findGroomingService(
            String username,
            Long appointmentId
    );
}
