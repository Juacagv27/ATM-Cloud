package com.atmcloud.config;

import com.atmcloud.model.Cliente;
import com.atmcloud.model.Billete;
import com.atmcloud.repository.ClienteRepository;
import com.atmcloud.repository.BilleteRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DatosIniciales {

    @Bean
    CommandLineRunner cargarDatos(
            ClienteRepository clienteRepository,
            BilleteRepository billeteRepository) {

        return args -> {

            // Registrar los clientes de prueba
            if (clienteRepository.count() == 0) {

                clienteRepository.save(new Cliente(
                        "1001001001",
                        "Carlos Ramirez",
                        500000.0,
                        "1234"
                ));

                clienteRepository.save(new Cliente(
                        "1002002002",
                        "Maria Gonzalez",
                        750000.0,
                        "2345"
                ));

                clienteRepository.save(new Cliente(
                        "1003003003",
                        "Andres Martinez",
                        1000000.0,
                        "3456"
                ));

                System.out.println("Clientes iniciales registrados.");
            }

            // Cargar inventario de billetes
            if (billeteRepository.count() == 0) {

                billeteRepository.save(new Billete(100000, 10));
                billeteRepository.save(new Billete(50000, 10));
                billeteRepository.save(new Billete(20000, 10));
                billeteRepository.save(new Billete(10000, 10));

                System.out.println("Inventario de billetes registrado.");
            }
        };
    }
}