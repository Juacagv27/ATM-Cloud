package com.atmcloud.repository;

import com.atmcloud.model.Transaccion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransaccionRepository extends JpaRepository<Transaccion, Long> {

    // Consultar transacciones realizadas por un cliente
    List<Transaccion> findByClienteOrigen_IdOrderByFechaDesc(Long clienteId);

    // Consultar transferencias recibidas por un cliente
    List<Transaccion> findByClienteDestino_IdOrderByFechaDesc(Long clienteId);
}