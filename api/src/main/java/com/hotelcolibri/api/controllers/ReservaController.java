package com.hotelcolibri.api.controllers;

import java.net.URI;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.hotelcolibri.api.dto.FacturaRequest;
import com.hotelcolibri.api.dto.PagoRequest;
import com.hotelcolibri.api.dto.ReservaRequest;
import com.hotelcolibri.api.model.EstadoReserva;
import com.hotelcolibri.api.model.ReservaModel;
import com.hotelcolibri.api.services.ReservaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/reservas")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> crear(@Valid @RequestBody ReservaRequest datos) {
        ReservaModel creada = reservaService.crear(datos);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.getId()).toUri();
        return ResponseEntity.created(location).body(Representaciones.reserva(creada));
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtener(@PathVariable Long id) {
        return Representaciones.reserva(reservaService.obtener(id));
    }

    // Filtros opcionales: ?estado=PENDIENTE&huespedId=1
    @GetMapping
    public List<Map<String, Object>> listar(@RequestParam(required = false) EstadoReserva estado,
                                            @RequestParam(required = false) Long huespedId) {
        return reservaService.listar(estado, huespedId).stream().map(Representaciones::reserva).toList();
    }

    // URI fija del enunciado
    @GetMapping("/{id}/cotizacion")
    public Map<String, Object> cotizar(@PathVariable Long id, @RequestParam String moneda) {
        BigDecimal monto = reservaService.cotizar(id, moneda);
        return Representaciones.cotizacion(monto, moneda);
    }

    // Las acciones del ciclo de vida son sub-recursos (sustantivos) y el verbo es el POST

    @PostMapping("/{id}/pago")
    public Map<String, Object> pagar(@PathVariable Long id, @Valid @RequestBody PagoRequest datos) {
        return Representaciones.reserva(reservaService.pagar(id, datos));
    }

    @PostMapping("/{id}/factura")
    public Map<String, Object> facturar(@PathVariable Long id, @Valid @RequestBody FacturaRequest datos) {
        return Representaciones.reserva(reservaService.facturar(id, datos));
    }

    @PostMapping("/{id}/cancelacion")
    public Map<String, Object> cancelar(@PathVariable Long id) {
        return Representaciones.reserva(reservaService.cancelar(id));
    }

    @PostMapping("/{id}/llegada")
    public Map<String, Object> llegada(@PathVariable Long id) {
        return Representaciones.reserva(reservaService.registrarLlegada(id));
    }

    @PostMapping("/{id}/salida")
    public Map<String, Object> salida(@PathVariable Long id) {
        return Representaciones.reserva(reservaService.registrarSalida(id));
    }
}
