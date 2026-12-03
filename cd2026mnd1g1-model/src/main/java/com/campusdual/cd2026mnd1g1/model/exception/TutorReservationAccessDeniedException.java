package com.campusdual.cd2026mnd1g1.model.exception;

/**
 * Indica que una cuenta de tutor de guardería cliente no puede consultar reservas internas.
 */
public class TutorReservationAccessDeniedException extends RuntimeException {

    /**
     * Crea el error de acceso a reservas internas desde una cuenta de guardería cliente.
     */
    public TutorReservationAccessDeniedException() {
        super("La consulta de reservas solo está disponible para tutores de un centro propio");
    }
}
