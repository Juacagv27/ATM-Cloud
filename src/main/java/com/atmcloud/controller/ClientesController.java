package com.atmcloud.controller;

import com.atmcloud.model.Cliente;
import com.atmcloud.service.ClienteService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/clientes")
public class ClientesController {

    private final ClienteService clienteService;

    public ClientesController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    // Convertir cliente en una respuesta sin mostrar el PIN
    private Map<String, Object> convertirRespuesta(Cliente cliente) {
        return Map.of(
                "id", cliente.getId(),
                "documento", cliente.getDocumento(),
                "nombre", cliente.getNombre(),
                "saldo", cliente.getSaldo()
        );
    }

    // Registrar cliente
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> registrar(@RequestBody Cliente cliente) {
        Cliente guardado = clienteService.guardarCliente(cliente);
        return convertirRespuesta(guardado);
    }

    // Consultar todos los clientes
    @GetMapping
    public List<Map<String, Object>> listar() {
        return clienteService.listarClientes()
                .stream()
                .map(this::convertirRespuesta)
                .toList();
    }

    // Consultar cliente por ID
    @GetMapping("/{id}")
    public Map<String, Object> buscar(@PathVariable Long id) {
        return convertirRespuesta(clienteService.buscarPorId(id));
    }

    // Actualizar cliente
    @PutMapping("/{id}")
    public Map<String, Object> actualizar(
            @PathVariable Long id,
            @RequestBody Cliente datos) {

        return convertirRespuesta(
                clienteService.actualizarCliente(id, datos));
    }

    // Eliminar cliente
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        clienteService.eliminarCliente(id);
    }
}