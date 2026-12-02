package com.hotelcolibri.api.exceptions;

// 500: algo fallo de nuestro lado (por ejemplo la BD despues de cobrar)
public class ErrorInternoException extends RuntimeException {

    public ErrorInternoException(String mensaje) {
        super(mensaje);
    }
}
