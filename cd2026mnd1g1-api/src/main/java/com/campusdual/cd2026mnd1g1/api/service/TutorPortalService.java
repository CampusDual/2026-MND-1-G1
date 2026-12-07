package com.campusdual.cd2026mnd1g1.api.service;

import com.campusdual.cd2026mnd1g1.api.dto.TutorDogDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogEditResultDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogCreateRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogCreateResultDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogUpdateRequestDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDogPageDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorAuthorizedPersonDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDailySummaryDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorDailySummaryDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorNotificationCountDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorNotificationDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorIncidentNoticeDetailDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorReservationDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorProfileDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorProfileEditResultDto;
import com.campusdual.cd2026mnd1g1.api.dto.TutorProfileUpdateRequestDto;

import java.util.List;

/**
 * Consultas privadas del tutor autenticado sobre sus perros.
 */
public interface TutorPortalService {

    /**
     * Consulta los datos personales de la ficha vinculada al tutor autenticado.
     */
    TutorProfileEditResultDto findMyProfile(String username);

    /**
     * Actualiza nombre, apellidos y teléfono de la ficha propia.
     */
    TutorProfileEditResultDto updateMyProfile(
            TutorProfileUpdateRequestDto request,
            String ifMatch,
            String username
    );

    /**
     * Lista perros asociados al tutor vinculado a la cuenta autenticada.
     *
     * @param username usuario autenticado
     * @param page índice de página
     * @param size número de resultados por página
     * @return página de perros visibles
     */
    TutorDogPageDto findMyDogs(String username, int page, int size);

    /**
     * Recupera una ficha solo si el perro pertenece al tutor autenticado.
     *
     * @param dogId identificador del perro
     * @param username usuario autenticado
     * @return ficha con campos expresamente permitidos
     */
    TutorDogDetailDto findMyDog(Long dogId, String username);

    /**
     * Recupera una ficha y su etiqueta de concurrencia en una sola lectura.
     *
     * @param dogId identificador del perro
     * @param username usuario autenticado
     * @return ficha y ETag calculado sobre sus datos editables
     */
    TutorDogEditResultDto findMyDogVersioned(Long dogId, String username);

    /**
     * Resuelve la referencia interna de foto después de comprobar la propiedad.
     *
     * @param dogId identificador del perro
     * @param username usuario autenticado
     * @return referencia almacenada, no destinada a la respuesta JSON
     */
    String findMyDogPhotoReference(Long dogId, String username);

    /**
     * Consulta las autorizaciones generales del tutor autenticado.
     *
     * @param username usuario autenticado
     * @return autorizaciones de nombre y teléfono
     */
    List<TutorAuthorizedPersonDto> findMyAuthorizedPersons(String username);

    /**
     * Lista los resúmenes publicados de un perro propio.
     *
     * @param dogId identificador del perro
     * @param username usuario autenticado
     * @return resúmenes publicados ordenados por fecha descendente
     */
    List<TutorDailySummaryDto> findMyDailySummaries(Long dogId, String username);

    /**
     * Lista las reservas de los perros del tutor de un centro propio.
     *
     * @param username usuario autenticado
     * @return reservas ordenadas por fecha ascendente
     */
    List<TutorReservationDto> findMyReservations(String username);

    /**
     * Recupera una reserva solo si pertenece a un perro del tutor autenticado.
     *
     * @param reservationId identificador de la reserva
     * @param username usuario autenticado
     * @return campos mínimos de la reserva
     */
    TutorReservationDto findMyReservation(Long reservationId, String username);

    /**
     * Recupera el contenido publicado de un resumen accesible al tutor.
     *
     * @param dogId identificador del perro
     * @param summaryId identificador del resumen
     * @param username usuario autenticado
     * @return detalle publicado
     */
    TutorDailySummaryDetailDto findMyDailySummary(Long dogId, Long summaryId, String username);

    /**
     * Registra de forma idempotente que el tutor ha abierto un resumen publicado.
     *
     * @param dogId identificador del perro
     * @param summaryId identificador del resumen
     * @param username usuario autenticado
     */
    void markMyDailySummaryAsViewed(Long dogId, Long summaryId, String username);

    /**
     * Calcula el número de resúmenes publicados aún no vistos por el tutor.
     *
     * @param username usuario autenticado
     * @return contador calculado desde los datos persistidos
     */
    TutorNotificationCountDto getMyNotificationCount(String username);

    /**
     * Lista resúmenes y avisos de incidencia visibles para el tutor autenticado.
     *
     * @param username usuario autenticado
     * @return novedades ordenadas de más reciente a más antigua
     */
    List<TutorNotificationDto> findMyNotifications(String username);

    /**
     * Consulta una incidencia comunicable perteneciente a un perro propio.
     *
     * @param incidentId identificador de incidencia
     * @param username usuario autenticado
     * @return detalle del aviso
     */
    TutorIncidentNoticeDetailDto findMyIncidentNotice(Long incidentId, String username);

    /**
     * Marca de forma idempotente un aviso propio como leído.
     *
     * @param incidentId identificador de incidencia
     * @param username usuario autenticado
     */
    void markMyIncidentNoticeAsRead(Long incidentId, String username);

    /**
     * Registra un perro y sus datos declarados por el tutor autenticado.
     *
     * @param request datos permitidos del perro
     * @param username usuario autenticado
     * @param idempotencyKey clave de reintento
     * @param payloadHash huella del contenido enviado
     * @param photoReference nombre local y aleatorio de la foto, si existe
     * @return ficha creada o resultado previo idempotente
     */
    TutorDogCreateResultDto createMyDog(
            TutorDogCreateRequestDto request,
            String username,
            String idempotencyKey,
            String payloadHash,
            String photoReference
    );

    /**
     * Actualiza una ficha propia y sus cuidados dentro de una transacción.
     *
     * @param dogId perro solicitado
     * @param request datos editables
     * @param username usuario autenticado
     * @param ifMatch versión leída por el cliente
     * @param replacementPhotoReference nueva foto validada, si existe
     * @return detalle actualizado y metadatos de compensación
     */
    TutorDogEditResultDto updateMyDog(
            Long dogId,
            TutorDogUpdateRequestDto request,
            String username,
            String ifMatch,
            String replacementPhotoReference
    );
}
