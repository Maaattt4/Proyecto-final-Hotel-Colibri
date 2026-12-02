package com.hotelcolibri.api.exceptions;

// 400: datos invalidos (fechas invertidas, fecha pasada...)
public class SolicitudInvalidaException extends RuntimeException {

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
