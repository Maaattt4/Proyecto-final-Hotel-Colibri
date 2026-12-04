package com.hotelcolibri.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "huespedes")
public class HuespedModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    @Column(nullable = false, length = 30)
    private String telefono;

    // DTO: lo que el cliente manda para registrar o modificar un huesped
    public record Request(
            @NotBlank String nombre,
            @NotBlank @Email String correo,
            @NotBlank String telefono) {
    }
}
