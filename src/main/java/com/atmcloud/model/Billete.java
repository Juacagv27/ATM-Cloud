package com.atmcloud.model;

import jakarta.persistence.*;

@Entity
@Table(name = "billetes")
public class Billete {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Integer denominacion;

    @Column(nullable = false)
    private Integer cantidad;

    // Constructor vacío requerido por JPA
    public Billete() {
    }

    // Constructor para crear billetes
    public Billete(Integer denominacion, Integer cantidad) {
        this.denominacion = denominacion;
        this.cantidad = cantidad;
    }

    // Calcular el valor total de esta denominación
    public Long calcularValorTotal() {
        return (long) denominacion * cantidad;
    }

    // Agregar billetes al cajero
    public void agregarBilletes(Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser positiva");
        }

        this.cantidad += cantidad;
    }

    // Retirar billetes del inventario
    public void retirarBilletes(Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser positiva");
        }

        if (this.cantidad < cantidad) {
            throw new IllegalArgumentException(
                    "No hay suficientes billetes disponibles");
        }

        this.cantidad -= cantidad;
    }

    // Getters y setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getDenominacion() {
        return denominacion;
    }

    public void setDenominacion(Integer denominacion) {
        this.denominacion = denominacion;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }
}