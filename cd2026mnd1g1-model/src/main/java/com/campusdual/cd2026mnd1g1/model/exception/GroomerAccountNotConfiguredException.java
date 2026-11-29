package com.campusdual.cd2026mnd1g1.model.exception;

/**
 * Indica que la cuenta de peluquero no tiene un vínculo operativo válido.
 */
public class GroomerAccountNotConfiguredException extends RuntimeException {

    /**
     * Crea el error de cuenta de peluquero sin vínculo operativo válido.
     *
     * @param message descripción segura del problema de configuración
     */
    public GroomerAccountNotConfiguredException(String message) {
        super(message);
    }
}
