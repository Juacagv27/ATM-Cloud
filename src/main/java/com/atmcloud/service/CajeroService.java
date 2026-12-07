package com.atmcloud.service;

import com.atmcloud.model.Billete;
import com.atmcloud.repository.BilleteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CajeroService {

    private final BilleteRepository billeteRepository;

    public CajeroService(BilleteRepository billeteRepository) {
        this.billeteRepository = billeteRepository;
    }

    // Consultar inventario de billetes
    public List<Billete> consultarInventario() {
        return billeteRepository.findAll();
    }

    // Calcular el dinero total disponible
    public double consultarDineroDisponible() {
        double total = 0;

        for (Billete billete : consultarInventario()) {
            total += billete.calcularValorTotal();
        }

        return total;
    }

    // Verificar disponibilidad de todas las denominaciones
    public boolean verificarDisponibilidad() {
        List<Billete> billetes = consultarInventario();

        if (billetes.isEmpty()) {
            return false;
        }

        for (Billete billete : billetes) {
            if (billete.getCantidad() <= 0) {
                return false;
            }
        }

        return true;
    }

    // Calcular los billetes necesarios para un retiro
    private Map<Integer, Integer> calcularDesglose(
            double valor, List<Billete> inventario) {

        Map<Integer, Integer> desglose = new LinkedHashMap<>();

        long restante = (long) valor;

        // Ordenar denominaciones de mayor a menor
        inventario.sort(
                (a, b) -> b.getDenominacion()
                        .compareTo(a.getDenominacion()));

        for (Billete billete : inventario) {

            int denominacion = billete.getDenominacion();
            int disponibles = billete.getCantidad();

            int necesarios = (int) (restante / denominacion);
            int entregar = Math.min(necesarios, disponibles);

            if (entregar > 0) {
                desglose.put(denominacion, entregar);
                restante -= (long) entregar * denominacion;
            }
        }

        if (restante != 0) {
            throw new IllegalArgumentException(
                    "El cajero no dispone de billetes suficientes "
                            + "para entregar el valor solicitado");
        }

        return desglose;
    }

    // Entregar efectivo y actualizar el inventario
    @Transactional
    public Map<Integer, Integer> dispensarBilletes(double valor) {

        if (valor <= 0 || valor != Math.floor(valor)) {
            throw new IllegalArgumentException(
                    "El valor debe ser un número entero positivo");
        }

        List<Billete> inventario = consultarInventario();

        Map<Integer, Integer> desglose =
                calcularDesglose(valor, inventario);

        for (Map.Entry<Integer, Integer> entrada :
                desglose.entrySet()) {

            Billete billete = billeteRepository
                    .findByDenominacion(entrada.getKey())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Denominación no encontrada"));

            billete.retirarBilletes(entrada.getValue());

            billeteRepository.save(billete);
        }

        return desglose;
    }

    // Registrar billetes en el cajero
    public Billete guardarBillete(Billete billete) {
        return billeteRepository.save(billete);
    }
}