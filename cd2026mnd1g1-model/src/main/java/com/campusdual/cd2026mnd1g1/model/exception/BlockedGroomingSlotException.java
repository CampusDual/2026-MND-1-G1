package com.campusdual.cd2026mnd1g1.model.exception;

/**
 * Indica que una cita se solapa con una actividad común bloqueada.
 */
public class BlockedGroomingSlotException extends RuntimeException {

    public BlockedGroomingSlotException(String message) {
        super(message);
    }
}
