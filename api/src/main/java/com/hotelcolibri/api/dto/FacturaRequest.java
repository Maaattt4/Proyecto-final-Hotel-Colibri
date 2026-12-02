package com.hotelcolibri.api.dto;

import jakarta.validation.constraints.NotBlank;

public record FacturaRequest(
        @NotBlank String rfc,
        @NotBlank String razonSocial) {
}
