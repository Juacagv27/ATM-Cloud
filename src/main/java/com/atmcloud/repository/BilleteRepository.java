package com.atmcloud.repository;

import com.atmcloud.model.Billete;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BilleteRepository extends JpaRepository<Billete, Long> {

    // Buscar billetes por denominación
    Optional<Billete> findByDenominacion(Integer denominacion);

    // Verificar si existe una denominación
    boolean existsByDenominacion(Integer denominacion);
}