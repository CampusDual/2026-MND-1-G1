package com.campusdual.cd2026mnd1g1.model.exception;

import com.campusdual.cd2026mnd1g1.model.entity.GroomingAppointmentStatus;

/**
 * Conflicto al intentar finalizar una cita que ya no está confirmada.
 */
public class GroomingAppointmentNotFinalizableException extends RuntimeException {

    private final GroomingAppointmentStatus currentStatus;

    /**
     * Crea el conflicto con el estado vigente de la cita.
     *
     * @param currentStatus estado actual no finalizable
     */
    public GroomingAppointmentNotFinalizableException(GroomingAppointmentStatus currentStatus) {
        super("La cita no se puede finalizar porque su estado actual es " + currentStatus.name());
        this.currentStatus = currentStatus;
    }

    public GroomingAppointmentStatus getCurrentStatus() {
        return currentStatus;
    }
}
