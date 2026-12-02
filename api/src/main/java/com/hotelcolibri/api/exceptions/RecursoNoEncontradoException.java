package com.hotelcolibri.api.exceptions;

// 404: la habitacion, huesped o reserva no existe
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
