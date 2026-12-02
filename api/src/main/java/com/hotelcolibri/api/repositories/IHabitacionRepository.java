package com.hotelcolibri.api.repositories;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.hotelcolibri.api.model.HabitacionModel;

@Repository
public interface IHabitacionRepository extends JpaRepository<HabitacionModel, Long> {

    boolean existsByNumero(String numero);

    boolean existsByNumeroAndIdNot(String numero, Long id);

    // Habitaciones que se pueden reservar en el rango: activas, con capacidad suficiente
    // y sin ninguna reserva (que no este cancelada) que se cruce con las fechas
    @Query("SELECT h FROM HabitacionModel h WHERE h.activa = true AND h.capacidad >= :huespedes "
            + "AND NOT EXISTS (SELECT r FROM ReservaModel r WHERE r.habitacion = h "
            + "AND r.estado <> com.hotelcolibri.api.model.EstadoReserva.CANCELADA "
            + "AND r.entrada <= :salida AND r.salida >= :entrada) ORDER BY h.numero")
    List<HabitacionModel> buscarDisponibles(@Param("entrada") LocalDate entrada,
                                            @Param("salida") LocalDate salida,
                                            @Param("huespedes") int huespedes);
}
