package com.atmcloud.controller;

import com.atmcloud.model.Billete;
import com.atmcloud.service.CajeroService;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cajero")
public class CajeroController {

    private final CajeroService cajeroService;

    public CajeroController(CajeroService cajeroService) {
        this.cajeroService = cajeroService;
    }

    // Consultar estado del cajero
    @GetMapping("/estado")
    public Map<String, Object> consultarEstado() {

        List<Billete> inventario =
                cajeroService.consultarInventario();

        boolean disponible =
                cajeroService.verificarDisponibilidad();

        double dineroDisponible =
                cajeroService.consultarDineroDisponible();

        List<Map<String, Object>> denominaciones =
                inventario.stream()
                        .map(billete -> Map.<String, Object>of(
                                "denominacion",
                                billete.getDenominacion(),
                                "cantidad",
                                billete.getCantidad(),
                                "valorTotal",
                                billete.calcularValorTotal()
                        ))
                        .toList();

        return Map.of(
                "disponible", disponible,
                "dineroDisponible", dineroDisponible,
                "denominaciones", denominaciones
        );
    }

    // Consultar inventario
    @GetMapping("/billetes")
    public List<Billete> consultarBilletes() {
        return cajeroService.consultarInventario();
    }
}