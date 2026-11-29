package com.campusdual.cd2026mnd1g1.model.exception;

/**
 * Indica que una cuenta no está vinculada a una guardería cliente activa.
 */
public class ClientGroomingAccountNotConfiguredException extends RuntimeException {

    public ClientGroomingAccountNotConfiguredException(String message) {
        super(message);
    }
}
