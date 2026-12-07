package com.atmcloud.repository;

import com.atmcloud.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    // Buscar un cliente por su documento
    Optional<Cliente> findByDocumento(String documento);

    // Verificar si ya existe un documento registrado
    boolean existsByDocumento(String documento);
}