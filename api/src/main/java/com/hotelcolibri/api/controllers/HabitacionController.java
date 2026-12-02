package com.hotelcolibri.api.controllers;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.hotelcolibri.api.dto.HabitacionRequest;
import com.hotelcolibri.api.exceptions.SolicitudInvalidaException;
import com.hotelcolibri.api.model.HabitacionModel;
import com.hotelcolibri.api.services.HabitacionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/habitaciones")
public class HabitacionController {

    private final HabitacionService habitacionService;

    public HabitacionController(HabitacionService habitacionService) {
        this.habitacionService = habitacionService;
    }

    // Sin parametros lista todas. Con entrada, salida y huespedes lista solo las disponibles
    @GetMapping
    public List<Map<String, Object>> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate entrada,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate salida,
            @RequestParam(required = false) Integer huespedes) {

        boolean pideDisponibilidad = entrada != null || salida != null || huespedes != null;

        List<HabitacionModel> habitaciones;
        if (pideDisponibilidad) {
            // si piden disponibilidad tienen que mandar los tres
            if (entrada == null || salida == null || huespedes == null) {
                throw new SolicitudInvalidaException("Para consultar disponibilidad hay que mandar entrada, salida y huespedes");
            }
            habitaciones = habitacionService.disponibles(entrada, salida, huespedes);
        } else {
            habitaciones = habitacionService.listar();
        }

        return habitaciones.stream().map(Representaciones::habitacion).toList();
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtener(@PathVariable Long id) {
        return Representaciones.habitacion(habitacionService.obtener(id));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody HabitacionRequest datos) {
        HabitacionModel creada = habitacionService.crear(datos);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.getId()).toUri();
        return ResponseEntity.created(location).body(Representaciones.habitacion(creada));
    }

    @PutMapping("/{id}")
    public Map<String, Object> actualizar(@PathVariable Long id, @Valid @RequestBody HabitacionRequest datos) {
        return Representaciones.habitacion(habitacionService.actualizar(id, datos));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        habitacionService.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}
