package com.campusdual.cd2026mnd1g1.model.service;

import com.campusdual.cd2026mnd1g1.model.entity.GroomingRequestEntity;

/**
 * Registra el aviso asociado a una transición B2B dentro de su transacción.
 */
public interface ClientGroomingNotificationRecorder {

    /**
     * Persiste un aviso para una solicitud B2B ya confirmada o rechazada.
     *
     * @param request solicitud que acaba de cambiar de estado
     */
    void recordTransition(GroomingRequestEntity request);
}
