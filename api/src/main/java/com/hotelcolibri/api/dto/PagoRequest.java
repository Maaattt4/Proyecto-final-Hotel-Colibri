package com.hotelcolibri.api.dto;

import jakarta.validation.constraints.NotBlank;

public record PagoRequest(
        @NotBlank String moneda,
        @NotBlank String tokenTarjeta) {
}
