package com.hotelcolibri.api.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.hotelcolibri.api.model.HuespedModel;

@Repository
public interface IHuespedRepository extends JpaRepository<HuespedModel, Long> {

    boolean existsByCorreo(String correo);

    boolean existsByCorreoAndIdNot(String correo, Long id);
}
