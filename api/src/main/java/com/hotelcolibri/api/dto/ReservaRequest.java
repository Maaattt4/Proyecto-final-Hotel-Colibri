package com.hotelcolibri.api.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// Ojo: aqui no hay campo de precio ni total, eso lo calcula el servidor
public record ReservaRequest(
        @NotNull Long huespedId,
        @NotNull Long habitacionId,
        @NotNull LocalDate entrada,
        @NotNull LocalDate salida,
        @NotNull @Min(1) Integer numHuespedes) {
}
