package com.atmcloud.service;

import com.atmcloud.model.Cliente;
import com.atmcloud.model.Transaccion;
import com.atmcloud.repository.ClienteRepository;
import com.atmcloud.repository.TransaccionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TransaccionService {

    private final ClienteRepository clienteRepository;
    private final TransaccionRepository transaccionRepository;
    private final CajeroService cajeroService;

    public TransaccionService(
            ClienteRepository clienteRepository,
            TransaccionRepository transaccionRepository,
            CajeroService cajeroService) {

        this.clienteRepository = clienteRepository;
        this.transaccionRepository = transaccionRepository;
        this.cajeroService = cajeroService;
    }

    // Realizar un retiro
    @Transactional
    public Transaccion retirar(String documento, double valor) {

        Cliente cliente = buscarCliente(documento);

        // Verificar que el cliente tenga saldo suficiente
        if (cliente.getSaldo() < valor) {
            throw new IllegalArgumentException(
                    "El cliente no tiene saldo suficiente");
        }

        // Entregar los billetes
        cajeroService.dispensarBilletes(valor);

        // Descontar el dinero de la cuenta
        cliente.retirar(valor);
        clienteRepository.save(cliente);

        // Registrar la transacción
        Transaccion transaccion = new Transaccion(
                "RETIRO", valor, cliente, null);

        return transaccionRepository.save(transaccion);
    }

    // Realizar una consignación
    @Transactional
    public Transaccion consignar(String documento, double valor) {

        Cliente cliente = buscarCliente(documento);

        cliente.consignar(valor);
        clienteRepository.save(cliente);

        Transaccion transaccion = new Transaccion(
                "CONSIGNACION", valor, cliente, null);

        return transaccionRepository.save(transaccion);
    }

    // Realizar una transferencia
    @Transactional
    public Transaccion transferir(
            String documentoOrigen,
            String documentoDestino,
            double valor) {

        if (documentoOrigen.equals(documentoDestino)) {
            throw new IllegalArgumentException(
                    "No puedes transferir dinero a tu propia cuenta");
        }

        Cliente origen = buscarCliente(documentoOrigen);
        Cliente destino = buscarCliente(documentoDestino);

        // Descontar dinero al cliente que envía
        origen.retirar(valor);

        // Agregar dinero al cliente que recibe
        destino.consignar(valor);

        clienteRepository.save(origen);
        clienteRepository.save(destino);

        // Registrar la transferencia
        Transaccion transaccion = new Transaccion(
                "TRANSFERENCIA", valor, origen, destino);

        return transaccionRepository.save(transaccion);
    }

    // Consultar historial de operaciones realizadas
    public List<Transaccion> consultarHistorial(Long clienteId) {
        return transaccionRepository
                .findByClienteOrigen_IdOrderByFechaDesc(clienteId);
    }

    // Consultar transferencias recibidas
    public List<Transaccion> consultarTransferenciasRecibidas(
            Long clienteId) {

        return transaccionRepository
                .findByClienteDestino_IdOrderByFechaDesc(clienteId);
    }

    // Buscar cliente por documento
    private Cliente buscarCliente(String documento) {
        return clienteRepository.findByDocumento(documento)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cliente no encontrado"));
    }
}