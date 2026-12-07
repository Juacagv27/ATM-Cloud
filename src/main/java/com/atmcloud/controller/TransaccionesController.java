package com.atmcloud.controller;

import com.atmcloud.model.Transaccion;
import com.atmcloud.service.TransaccionService;
import com.atmcloud.service.SesionService;
import com.atmcloud.service.SesionService.SesionInfo;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transacciones")
public class TransaccionesController {

    private final TransaccionService transaccionService;
    private final SesionService sesionService;

    public TransaccionesController(
            TransaccionService transaccionService,
            SesionService sesionService) {

        this.transaccionService = transaccionService;
        this.sesionService = sesionService;
    }

    // Verificar sesión y comprobar identidad del cliente
    private SesionInfo exigirSesion(
            String sessionId,
            String documento) {

        SesionInfo sesion =
                sesionService.validarYActualizar(sessionId);

        if (sesion == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Sesión inválida o expirada. Inicia sesión nuevamente."
            );
        }

        if (documento != null
                && !sesion.getDocumento().equals(documento)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puedes realizar operaciones con otra cuenta."
            );
        }

        return sesion;
    }

    // Preparar respuesta y cerrar sesión después de una operación exitosa
    private Map<String, Object> convertirRespuestaYcerrarSesion(
            Transaccion transaccion,
            String sessionId) {

        Map<String, Object> respuesta = new LinkedHashMap<>();

        respuesta.put("operacionExitosa", true);
        respuesta.put("id", transaccion.getId());
        respuesta.put("tipo", transaccion.getTipo());
        respuesta.put("valor", transaccion.getValor());
        respuesta.put("fecha", transaccion.getFecha());

        respuesta.put(
                "clienteOrigen",
                transaccion.getClienteOrigen().getDocumento()
        );

        respuesta.put(
                "clienteDestino",
                transaccion.getClienteDestino() == null
                        ? "No aplica"
                        : transaccion.getClienteDestino().getDocumento()
        );

        // Saldo actualizado del cliente que realiza la operación
        respuesta.put(
                "saldoActual",
                transaccion.getClienteOrigen().getSaldo()
        );

        // Saldo del destinatario cuando se realiza una transferencia
        if (transaccion.getClienteDestino() != null) {
            respuesta.put(
                    "saldoDestinoActual",
                    transaccion.getClienteDestino().getSaldo()
            );
        }

        // Cerrar sesión después de completar la operación


        respuesta.put("sesionCerrada", false);
        respuesta.put(
                "mensaje",
                "Operación realizada correctamente."
        );

        return respuesta;
    }

    // Realizar retiro
    @PostMapping("/retiro")
    public Map<String, Object> retirar(
            @RequestHeader(value = "X-Session-Id", required = false)
            String sessionId,
            @RequestBody OperacionRequest solicitud) {

        exigirSesion(sessionId, solicitud.getDocumento());

        Transaccion transaccion = transaccionService.retirar(
                solicitud.getDocumento(),
                solicitud.getValor()
        );

        return convertirRespuestaYcerrarSesion(
                transaccion,
                sessionId
        );
    }

    // Realizar consignación
    @PostMapping("/consignacion")
    public Map<String, Object> consignar(
            @RequestHeader(value = "X-Session-Id", required = false)
            String sessionId,
            @RequestBody OperacionRequest solicitud) {

        exigirSesion(sessionId, solicitud.getDocumento());

        Transaccion transaccion = transaccionService.consignar(
                solicitud.getDocumento(),
                solicitud.getValor()
        );

        return convertirRespuestaYcerrarSesion(
                transaccion,
                sessionId
        );
    }

    // Realizar transferencia
    @PostMapping("/transferencia")
    public Map<String, Object> transferir(
            @RequestHeader(value = "X-Session-Id", required = false)
            String sessionId,
            @RequestBody TransferenciaRequest solicitud) {

        exigirSesion(sessionId, solicitud.getDocumentoOrigen());

        Transaccion transaccion = transaccionService.transferir(
                solicitud.getDocumentoOrigen(),
                solicitud.getDocumentoDestino(),
                solicitud.getValor()
        );

        return convertirRespuestaYcerrarSesion(
                transaccion,
                sessionId
        );
    }

    // Consultar historial de operaciones realizadas
    @GetMapping("/historial/{clienteId}")
    public List<Map<String, Object>> consultarHistorial(
            @RequestHeader(value = "X-Session-Id", required = false)
            String sessionId,
            @PathVariable Long clienteId) {

        SesionInfo sesion = exigirSesion(sessionId, null);

        if (!sesion.getClienteId().equals(clienteId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puedes consultar el historial de otro cliente."
            );
        }

        return transaccionService.consultarHistorial(clienteId)
                .stream()
                .map(this::convertirRespuestaHistorial)
                .toList();
    }

    // Consultar transferencias recibidas
    @GetMapping("/recibidas/{clienteId}")
    public List<Map<String, Object>> consultarRecibidas(
            @RequestHeader(value = "X-Session-Id", required = false)
            String sessionId,
            @PathVariable Long clienteId) {

        SesionInfo sesion = exigirSesion(sessionId, null);

        if (!sesion.getClienteId().equals(clienteId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puedes consultar las transferencias de otro cliente."
            );
        }

        return transaccionService
                .consultarTransferenciasRecibidas(clienteId)
                .stream()
                .map(this::convertirRespuestaHistorial)
                .toList();
    }

    // Respuesta para consultar el historial
    private Map<String, Object> convertirRespuestaHistorial(
            Transaccion transaccion) {

        Map<String, Object> respuesta = new LinkedHashMap<>();

        respuesta.put("id", transaccion.getId());
        respuesta.put("tipo", transaccion.getTipo());
        respuesta.put("valor", transaccion.getValor());
        respuesta.put("fecha", transaccion.getFecha());

        respuesta.put(
                "clienteOrigen",
                transaccion.getClienteOrigen().getDocumento()
        );

        respuesta.put(
                "clienteDestino",
                transaccion.getClienteDestino() == null
                        ? "No aplica"
                        : transaccion.getClienteDestino().getDocumento()
        );

        return respuesta;
    }

    // Datos recibidos para retiros y consignaciones
    public static class OperacionRequest {

        private String documento;
        private double valor;

        public String getDocumento() {
            return documento;
        }

        public void setDocumento(String documento) {
            this.documento = documento;
        }

        public double getValor() {
            return valor;
        }

        public void setValor(double valor) {
            this.valor = valor;
        }
    }

    // Datos recibidos para transferencias
    public static class TransferenciaRequest {

        private String documentoOrigen;
        private String documentoDestino;
        private double valor;

        public String getDocumentoOrigen() {
            return documentoOrigen;
        }

        public void setDocumentoOrigen(String documentoOrigen) {
            this.documentoOrigen = documentoOrigen;
        }

        public String getDocumentoDestino() {
            return documentoDestino;
        }

        public void setDocumentoDestino(String documentoDestino) {
            this.documentoDestino = documentoDestino;
        }

        public double getValor() {
            return valor;
        }

        public void setValor(double valor) {
            this.valor = valor;
        }
    }
}