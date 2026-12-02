package com.hotelcolibri.api.controllers;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hotelcolibri.api.soap.DivisasSoapClient;

@RestController
@RequestMapping("/api/v1/divisas")
public class DivisaController {

    private final DivisasSoapClient divisas;

    public DivisaController(DivisasSoapClient divisas) {
        this.divisas = divisas;
    }

    // URI fija del enunciado. El cliente solo ve una lista de codigos, no sabe que detras hay SOAP
    @GetMapping
    public List<String> monedas() {
        return divisas.listarMonedas();
    }
}
