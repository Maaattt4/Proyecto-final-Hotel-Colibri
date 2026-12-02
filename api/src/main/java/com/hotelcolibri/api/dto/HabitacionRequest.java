package com.hotelcolibri.api.dto;

import java.math.BigDecimal;

import com.hotelcolibri.api.model.TipoHabitacion;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record HabitacionRequest(
        @NotBlank String numero,
        @NotNull TipoHabitacion tipo,
        @NotNull @Min(1) Integer capacidad,
        @NotNull @DecimalMin("0.01") BigDecimal precioNoche,
        Boolean activa) {
}
