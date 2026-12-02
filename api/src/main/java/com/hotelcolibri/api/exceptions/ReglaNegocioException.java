package com.hotelcolibri.api.exceptions;

// 422: la peticion esta bien escrita pero rompe una regla (capacidad, habitacion inactiva)
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
