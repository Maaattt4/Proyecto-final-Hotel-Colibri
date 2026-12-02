package com.hotelcolibri.api.services;

import static com.hotelcolibri.api.Constantes.*;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import com.hotelcolibri.api.dto.HabitacionRequest;
import com.hotelcolibri.api.exceptions.ConflictoException;
import com.hotelcolibri.api.exceptions.RecursoNoEncontradoException;
import com.hotelcolibri.api.exceptions.SolicitudInvalidaException;
import com.hotelcolibri.api.model.HabitacionModel;
import com.hotelcolibri.api.repositories.IHabitacionRepository;

@Service
public class HabitacionService {

    private final IHabitacionRepository habitacionRepository;

    public HabitacionService(IHabitacionRepository habitacionRepository) {
        this.habitacionRepository = habitacionRepository;
    }

    public List<HabitacionModel> listar() {
        return habitacionRepository.findAll();
    }

    public HabitacionModel obtener(Long id) {
        return habitacionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la habitacion " + id));
    }

    public HabitacionModel crear(HabitacionRequest datos) {
        if (habitacionRepository.existsByNumero(datos.numero())) {
            throw new ConflictoException(MSG_NUMERO_DUPLICADO + datos.numero());
        }

        HabitacionModel habitacion = new HabitacionModel();
        copiarDatos(habitacion, datos);
        return habitacionRepository.save(habitacion);
    }

    public HabitacionModel actualizar(Long id, HabitacionRequest datos) {
        HabitacionModel habitacion = obtener(id);

        // el numero tiene que seguir siendo unico (sin contar a esta misma habitacion)
        if (habitacionRepository.existsByNumeroAndIdNot(datos.numero(), id)) {
            throw new ConflictoException(MSG_NUMERO_DUPLICADO + datos.numero());
        }

        copiarDatos(habitacion, datos);
        return habitacionRepository.save(habitacion);
    }

    // DELETE no borra nada: la habitacion se desactiva para no perder sus reservas
    public void desactivar(Long id) {
        HabitacionModel habitacion = obtener(id);
        habitacion.setActiva(false);
        habitacionRepository.save(habitacion);
    }

    public List<HabitacionModel> disponibles(LocalDate entrada, LocalDate salida, int huespedes) {
        if (!salida.isAfter(entrada)) {
            throw new SolicitudInvalidaException(MSG_FECHAS_INVALIDAS);
        }
        if (huespedes < 1) {
            throw new SolicitudInvalidaException("El numero de huespedes debe ser al menos 1");
        }

        return habitacionRepository.buscarDisponibles(entrada, salida, huespedes);
    }


    private void copiarDatos(HabitacionModel habitacion, HabitacionRequest datos) {
        habitacion.setNumero(datos.numero());
        habitacion.setTipo(datos.tipo());
        habitacion.setCapacidad(datos.capacidad());
        habitacion.setPrecioNoche(datos.precioNoche());
        // si no mandan "activa" se queda como estaba (o activa si es nueva)
        if (datos.activa() != null) {
            habitacion.setActiva(datos.activa());
        }
    }
}
