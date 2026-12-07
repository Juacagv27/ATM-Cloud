package com.atmcloud.service;

import com.atmcloud.model.Cliente;
import com.atmcloud.repository.ClienteRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final ClienteRepository clienteRepository;

    public AuthService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    // Validar documento y PIN
    @Transactional
    public AuthResult autenticar(String documento, String clave) {

        // Validar que el PIN tenga cuatro dígitos
        if (clave == null || !clave.matches("\\d{4}")) {
            return new AuthResult(
                    false,
                    "El PIN debe contener cuatro dígitos",
                    "FORMATO_INVALIDO",
                    null,
                    0
            );
        }

        // Buscar el cliente por documento
        Cliente cliente = clienteRepository
                .findByDocumento(documento)
                .orElse(null);

        if (cliente == null) {
            return new AuthResult(
                    false,
                    "Documento no registrado",
                    "NO_ENCONTRADO",
                    null,
                    0
            );
        }

        LocalDateTime ahora = LocalDateTime.now();

        // Verificar si la cuenta está bloqueada
        if (cliente.getBloqueadoHasta() != null) {

            if (ahora.isBefore(cliente.getBloqueadoHasta())) {

                return new AuthResult(
                        false,
                        "Cuenta bloqueada hasta: "
                                + cliente.getBloqueadoHasta(),
                        "BLOQUEADO",
                        null,
                        0
                );
            }

            // Si terminó el bloqueo, restablecer los intentos
            cliente.setBloqueadoHasta(null);
            cliente.setIntentosFallidos(0);
        }

        // Comparar el PIN
        if (cliente.getClave() != null
                && cliente.getClave().equals(clave)) {

            cliente.setIntentosFallidos(0);
            cliente.setBloqueadoHasta(null);

            clienteRepository.save(cliente);

            return new AuthResult(
                    true,
                    "Inicio de sesión exitoso",
                    "OK",
                    cliente,
                    3
            );
        }

        // Registrar el intento incorrecto
        int intentos = cliente.getIntentosFallidos() == null
                ? 1
                : cliente.getIntentosFallidos() + 1;

        cliente.setIntentosFallidos(intentos);

        // Bloquear después de tres intentos
        if (intentos >= 3) {

            LocalDateTime fechaBloqueo = ahora.plusMinutes(10);

            cliente.setBloqueadoHasta(fechaBloqueo);

            clienteRepository.save(cliente);

            return new AuthResult(
                    false,
                    "Cuenta bloqueada por diez minutos. "
                            + "Intenta nuevamente después de: "
                            + fechaBloqueo,
                    "BLOQUEADO",
                    null,
                    0
            );
        }

        // Guardar el intento fallido
        clienteRepository.save(cliente);

        int intentosRestantes = 3 - intentos;

        return new AuthResult(
                false,
                "PIN incorrecto. Intentos restantes: "
                        + intentosRestantes,
                "PIN_INCORRECTO",
                null,
                intentosRestantes
        );
    }

    // Resultado de la autenticación
    public static class AuthResult {

        private final boolean autenticado;
        private final String mensaje;
        private final String codigo;
        private final Cliente cliente;
        private final int intentosRestantes;

        public AuthResult(
                boolean autenticado,
                String mensaje,
                String codigo,
                Cliente cliente,
                int intentosRestantes) {

            this.autenticado = autenticado;
            this.mensaje = mensaje;
            this.codigo = codigo;
            this.cliente = cliente;
            this.intentosRestantes = intentosRestantes;
        }

        public boolean isAutenticado() {
            return autenticado;
        }

        public String getMensaje() {
            return mensaje;
        }

        public String getCodigo() {
            return codigo;
        }

        public Cliente getCliente() {
            return cliente;
        }

        public int getIntentosRestantes() {
            return intentosRestantes;
        }
    }
}