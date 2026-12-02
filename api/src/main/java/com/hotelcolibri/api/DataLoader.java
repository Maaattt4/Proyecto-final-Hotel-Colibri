package com.hotelcolibri.api;

import java.math.BigDecimal;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.hotelcolibri.api.model.HabitacionModel;
import com.hotelcolibri.api.model.TipoHabitacion;
import com.hotelcolibri.api.repositories.IHabitacionRepository;

// Al arrancar mete las habitaciones iniciales del enunciado (solo si no existen)
@Component
public class DataLoader implements CommandLineRunner {

    private final IHabitacionRepository habitacionRepository;

    public DataLoader(IHabitacionRepository habitacionRepository) {
        this.habitacionRepository = habitacionRepository;
    }

    @Override
    public void run(String... args) {
        crearSiNoExiste("101", TipoHabitacion.SENCILLA, 1, "1200.00");
        crearSiNoExiste("102", TipoHabitacion.DOBLE, 2, "1800.00");
        crearSiNoExiste("201", TipoHabitacion.SUITE, 4, "3500.00");
    }

    private void crearSiNoExiste(String numero, TipoHabitacion tipo, int capacidad, String precio) {
        if (habitacionRepository.existsByNumero(numero)) {
            return;
        }
        HabitacionModel h = new HabitacionModel();
        h.setNumero(numero);
        h.setTipo(tipo);
        h.setCapacidad(capacidad);
        h.setPrecioNoche(new BigDecimal(precio));
        h.setActiva(true);
        habitacionRepository.save(h);
    }
}
