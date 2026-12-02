package com.hotelcolibri.api.services;

import static com.hotelcolibri.api.Constantes.*;

import java.util.List;

import org.springframework.stereotype.Service;

import com.hotelcolibri.api.dto.HuespedRequest;
import com.hotelcolibri.api.exceptions.ConflictoException;
import com.hotelcolibri.api.exceptions.RecursoNoEncontradoException;
import com.hotelcolibri.api.model.HuespedModel;
import com.hotelcolibri.api.repositories.IHuespedRepository;

@Service
public class HuespedService {

    private final IHuespedRepository huespedRepository;

    public HuespedService(IHuespedRepository huespedRepository) {
        this.huespedRepository = huespedRepository;
    }

    public List<HuespedModel> listar() {
        return huespedRepository.findAll();
    }

    public HuespedModel obtener(Long id) {
        return huespedRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el huesped " + id));
    }

    public HuespedModel crear(HuespedRequest datos) {
        if (huespedRepository.existsByCorreo(datos.correo())) {
            throw new ConflictoException(MSG_CORREO_DUPLICADO + datos.correo());
        }

        HuespedModel huesped = new HuespedModel();
        huesped.setNombre(datos.nombre());
        huesped.setCorreo(datos.correo());
        huesped.setTelefono(datos.telefono());
        return huespedRepository.save(huesped);
    }

    public HuespedModel actualizar(Long id, HuespedRequest datos) {
        HuespedModel huesped = obtener(id);

        if (huespedRepository.existsByCorreoAndIdNot(datos.correo(), id)) {
            throw new ConflictoException(MSG_CORREO_DUPLICADO + datos.correo());
        }

        huesped.setNombre(datos.nombre());
        huesped.setCorreo(datos.correo());
        huesped.setTelefono(datos.telefono());
        return huespedRepository.save(huesped);
    }
}
