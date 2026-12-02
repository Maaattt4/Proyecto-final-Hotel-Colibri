package com.hotelcolibri.api.controllers;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.hotelcolibri.api.dto.HuespedRequest;
import com.hotelcolibri.api.model.HuespedModel;
import com.hotelcolibri.api.services.HuespedService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/huespedes")
public class HuespedController {

    private final HuespedService huespedService;

    public HuespedController(HuespedService huespedService) {
        this.huespedService = huespedService;
    }

    @GetMapping
    public List<Map<String, Object>> listar() {
        return huespedService.listar().stream().map(Representaciones::huesped).toList();
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtener(@PathVariable Long id) {
        return Representaciones.huesped(huespedService.obtener(id));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody HuespedRequest datos) {
        HuespedModel creado = huespedService.crear(datos);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.getId()).toUri();
        return ResponseEntity.created(location).body(Representaciones.huesped(creado));
    }

    @PutMapping("/{id}")
    public Map<String, Object> actualizar(@PathVariable Long id, @Valid @RequestBody HuespedRequest datos) {
        return Representaciones.huesped(huespedService.actualizar(id, datos));
    }
}
