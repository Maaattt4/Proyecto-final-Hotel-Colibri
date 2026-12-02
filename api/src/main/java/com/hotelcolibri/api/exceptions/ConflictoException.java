package com.hotelcolibri.api.exceptions;

// 409: habitacion ocupada, transicion de estado invalida, dato repetido...
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
