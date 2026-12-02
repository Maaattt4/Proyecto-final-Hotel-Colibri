package com.hotelcolibri.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record HuespedRequest(
        @NotBlank String nombre,
        @NotBlank @Email String correo,
        @NotBlank String telefono) {
}
