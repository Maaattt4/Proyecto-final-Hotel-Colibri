package com.hotelcolibri.api.repositories;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.hotelcolibri.api.model.EstadoReserva;
import com.hotelcolibri.api.model.ReservaModel;

@Repository
public interface IReservaRepository extends JpaRepository<ReservaModel, Long> {

    // Regla de no traslape: dos reservas se cruzan si comparten alguna noche.
    // Comparacion estricta: la salida de una puede coincidir con la entrada de otra
    // Las canceladas no cuentan
    @Query("SELECT COUNT(r) > 0 FROM ReservaModel r WHERE r.habitacion.id = :habitacionId "
            + "AND r.estado <> com.hotelcolibri.api.model.EstadoReserva.CANCELADA "
            + "AND r.entrada < :salida AND r.salida > :entrada")
    boolean existeTraslape(@Param("habitacionId") Long habitacionId,
                           @Param("entrada") LocalDate entrada,
                           @Param("salida") LocalDate salida);

    @Query("SELECT r FROM ReservaModel r WHERE (:estado IS NULL OR r.estado = :estado) "
            + "AND (:huespedId IS NULL OR r.huesped.id = :huespedId) ORDER BY r.id")
    List<ReservaModel> filtrar(@Param("estado") EstadoReserva estado,
                               @Param("huespedId") Long huespedId);
}
