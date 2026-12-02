package com.campusdual.cd2026mnd1g1.model.exception;

/**
 * Indica que la cuenta gerente no tiene un vínculo operativo válido con un centro propio.
 */
public class ManagerAccountNotConfiguredException extends RuntimeException {

    public ManagerAccountNotConfiguredException(String message) {
        super(message);
    }
}
