package com.hotelcolibri.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "habitaciones")
public class HabitacionModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // El numero es texto porque asi lo manejan en el hotel (101, 102, 201...)
    @Column(nullable = false, unique = true, length = 10)
    private String numero;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoHabitacion tipo;

    @Column(nullable = false)
    private Integer capacidad;

    // BigDecimal para el dinero, nunca double
    @Column(name = "precio_noche", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioNoche;

    // Las habitaciones con reservas no se borran, solo se desactivan
    @Column(nullable = false)
    private Boolean activa = true;

    // DTO: lo que el cliente manda para crear o modificar una habitacion
    public record Request(
            @NotBlank String numero,
            @NotNull TipoHabitacion tipo,
            @NotNull @Min(1) Integer capacidad,
            @NotNull @DecimalMin("0.01") BigDecimal precioNoche,
            Boolean activa) {
    }
}
