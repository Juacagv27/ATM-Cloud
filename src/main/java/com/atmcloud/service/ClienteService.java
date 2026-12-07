package com.atmcloud.service;

import com.atmcloud.model.Cliente;
import com.atmcloud.repository.ClienteRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    // Registrar un cliente
    public Cliente guardarCliente(Cliente cliente) {
        if (clienteRepository.existsByDocumento(cliente.getDocumento())) {
            throw new IllegalArgumentException(
                    "Ya existe un cliente con ese documento");
        }

        return clienteRepository.save(cliente);
    }

    // Consultar todos los clientes
    public List<Cliente> listarClientes() {
        return clienteRepository.findAll();
    }

    // Buscar cliente por ID
    public Cliente buscarPorId(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cliente no encontrado"));
    }

    // Buscar cliente por documento
    public Cliente buscarPorDocumento(String documento) {
        return clienteRepository.findByDocumento(documento)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cliente no encontrado"));
    }

    // Actualizar información de un cliente
    public Cliente actualizarCliente(Long id, Cliente datos) {
        Cliente cliente = buscarPorId(id);

        cliente.setNombre(datos.getNombre());
        cliente.setDocumento(datos.getDocumento());

        return clienteRepository.save(cliente);
    }

    // Eliminar un cliente
    public void eliminarCliente(Long id) {
        Cliente cliente = buscarPorId(id);
        clienteRepository.delete(cliente);
    }
}