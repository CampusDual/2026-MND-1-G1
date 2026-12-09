package com.campusdual.cd2026mnd1g1.model.exception;

/**
 * Indica que el peluquero ya tiene una cita que ocupa la franja solicitada.
 */
public class GroomingSlotUnavailableException extends RuntimeException {

    public GroomingSlotUnavailableException(String message) {
        super(message);
    }
}
