package com.atmcloud.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "clientes")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String documento;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private double saldo = 0.0;

    @Column(nullable = false)
    private String clave;

    private Integer intentosFallidos = 0;

    private LocalDateTime bloqueadoHasta;

    // Constructor vacío requerido por JPA
    public Cliente() {
    }

    // Constructor para crear clientes
    public Cliente(String documento, String nombre,
                   double saldo, String clave) {
        this.documento = documento;
        this.nombre = nombre;
        this.saldo = saldo;
        this.clave = clave;
        this.intentosFallidos = 0;
    }

    // Consultar saldo
    public double consultarSaldo() {
        return this.saldo;
    }

    // Consignar dinero
    public void consignar(double valor) {
        if (valor <= 0) {
            throw new IllegalArgumentException(
                    "El valor de la consignación debe ser positivo");
        }

        this.saldo += valor;
    }

    // Retirar dinero
    public void retirar(double valor) {
        if (valor <= 0) {
            throw new IllegalArgumentException(
                    "El valor del retiro debe ser positivo");
        }

        if (this.saldo < valor) {
            throw new IllegalArgumentException(
                    "Saldo insuficiente");
        }

        this.saldo -= valor;
    }

    // Getters y setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public double getSaldo() {
        return saldo;
    }

    public void setSaldo(double saldo) {
        this.saldo = saldo;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public Integer getIntentosFallidos() {
        return intentosFallidos;
    }

    public void setIntentosFallidos(Integer intentosFallidos) {
        this.intentosFallidos = intentosFallidos;
    }

    public LocalDateTime getBloqueadoHasta() {
        return bloqueadoHasta;
    }

    public void setBloqueadoHasta(LocalDateTime bloqueadoHasta) {
        this.bloqueadoHasta = bloqueadoHasta;
    }
}