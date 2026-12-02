package com.hotelcolibri.api.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "reservas")
public class ReservaModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_huesped", nullable = false)
    private HuespedModel huesped;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_habitacion", nullable = false)
    private HabitacionModel habitacion;

    // LocalDate porque solo nos importa el dia, no la hora
    @Column(nullable = false)
    private LocalDate entrada;

    @Column(nullable = false)
    private LocalDate salida;

    @Column(name = "num_huespedes", nullable = false)
    private Integer numHuespedes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReserva estado;

    // El total lo calcula el servidor, el cliente nunca lo manda
    @Column(name = "total_mxn", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalMxn;

    // Estos cuatro se llenan hasta que se paga / factura
    @Column(name = "folio_pago", length = 20)
    private String folioPago;

    @Column(name = "moneda_pago", length = 3)
    private String monedaPago;

    @Column(name = "monto_pagado", precision = 12, scale = 2)
    private BigDecimal montoPagado;

    @Column(name = "folio_factura", length = 20)
    private String folioFactura;
}
