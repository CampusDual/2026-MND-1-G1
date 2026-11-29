package com.campusdual.cd2026mnd1g1.api.service;

import com.campusdual.cd2026mnd1g1.api.dto.GroomerAssignedServiceDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomerAssignedServiceDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomerDogGroomingProfileDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingServiceCompletionDto;
import com.campusdual.cd2026mnd1g1.api.dto.GroomingServiceCompletionRequestDto;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato para consultar y finalizar los servicios del peluquero autenticado.
 */
public interface GroomerAssignedServicesService {

    /**
     * Consulta las citas confirmadas del peluquero autenticado para un día.
     *
     * @param date día solicitado, o {@code null} para el día actual
     * @param username usuario autenticado
     * @return citas ordenadas por fecha y hora
     */
    List<GroomerAssignedServiceDto> findAssignedServices(LocalDate date, String username);

    /**
     * Consulta una cita confirmada asignada al peluquero autenticado.
     *
     * @param appointmentId identificador de la cita
     * @param username usuario autenticado
     * @return detalle de la cita
     */
    GroomerAssignedServiceDetailDto findAssignedService(Long appointmentId, String username);

    /**
     * Consulta los datos autorizados de la ficha del perro de una cita propia confirmada.
     *
     * @param appointmentId identificador de la cita
     * @param username usuario autenticado
     * @return datos de pelaje y conducta permitidos para peluquería
     */
    GroomerDogGroomingProfileDto findAssignedDogProfile(Long appointmentId, String username);

    /**
     * Registra las observaciones opcionales y finaliza atómicamente una cita propia confirmada.
     *
     * @param appointmentId identificador de la cita
     * @param request observaciones permitidas
     * @param username usuario autenticado
     * @return confirmación de la cita finalizada
     */
    GroomingServiceCompletionDto completeAssignedService(
            Long appointmentId,
            GroomingServiceCompletionRequestDto request,
            String username
    );
}
