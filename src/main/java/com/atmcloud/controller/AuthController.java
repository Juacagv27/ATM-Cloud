package com.atmcloud.controller;

import com.atmcloud.service.AuthService;
import com.atmcloud.service.AuthService.AuthResult;
import com.atmcloud.service.SesionService;
import com.atmcloud.service.SesionService.SesionInfo;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SesionService sesionService;

    public AuthController(
            AuthService authService,
            SesionService sesionService) {

        this.authService = authService;
        this.sesionService = sesionService;
    }

    // Iniciar sesión
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> iniciarSesion(
            @RequestBody LoginRequest solicitud) {

        AuthResult resultado = authService.autenticar(
                solicitud.getDocumento(),
                solicitud.getClave()
        );

        Map<String, Object> respuesta = new LinkedHashMap<>();

        respuesta.put("autenticado", resultado.isAutenticado());
        respuesta.put("mensaje", resultado.getMensaje());

        if (resultado.isAutenticado()) {

            // Crear sesión para el cliente autenticado
            SesionInfo sesion = sesionService.crearSesion(
                    resultado.getCliente()
            );

            respuesta.put("clienteId", resultado.getCliente().getId());
            respuesta.put("documento",
                    resultado.getCliente().getDocumento());
            respuesta.put("nombre",
                    resultado.getCliente().getNombre());
            respuesta.put("saldo",
                    resultado.getCliente().getSaldo());

            respuesta.put("sessionId", sesion.getSessionId());
            respuesta.put("ultimaActividad", sesion.getUltimaActividad());
            respuesta.put("expiraEn", sesion.getExpiraEn());
            respuesta.put("tiempoInactividadSegundos", 180);

            return ResponseEntity.ok(respuesta);
        }

        respuesta.put("intentosRestantes",
                resultado.getIntentosRestantes());

        HttpStatus estado;

        switch (resultado.getCodigo()) {

            case "FORMATO_INVALIDO":
                estado = HttpStatus.BAD_REQUEST;
                break;

            case "NO_ENCONTRADO":
                estado = HttpStatus.NOT_FOUND;
                break;

            case "BLOQUEADO":
                estado = HttpStatus.LOCKED;
                break;

            default:
                estado = HttpStatus.UNAUTHORIZED;
                break;
        }

        return ResponseEntity.status(estado).body(respuesta);
    }

    // Consultar y renovar una sesión activa
    @GetMapping("/sesion")
    public ResponseEntity<Map<String, Object>> consultarSesion(
            @RequestHeader(value = "X-Session-Id", required = false)
            String sessionId) {

        SesionInfo sesion =
                sesionService.validarYActualizar(sessionId);

        Map<String, Object> respuesta = new LinkedHashMap<>();

        if (sesion == null) {

            respuesta.put("activa", false);
            respuesta.put("mensaje",
                    "La sesión no existe o ha expirado");

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(respuesta);
        }

        respuesta.put("activa", true);
        respuesta.put("mensaje", "Sesión activa");
        respuesta.put("clienteId", sesion.getClienteId());
        respuesta.put("documento", sesion.getDocumento());
        respuesta.put("nombre", sesion.getNombre());
        respuesta.put("ultimaActividad", sesion.getUltimaActividad());
        respuesta.put("expiraEn", sesion.getExpiraEn());

        return ResponseEntity.ok(respuesta);
    }

    // Cerrar sesión manualmente
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> cerrarSesion(
            @RequestHeader(value = "X-Session-Id", required = false)
            String sessionId) {

        boolean cerrada = sesionService.cerrarSesion(sessionId);

        Map<String, Object> respuesta = new LinkedHashMap<>();

        respuesta.put("cerrada", cerrada);
        respuesta.put(
                "mensaje",
                cerrada
                        ? "Sesión cerrada correctamente"
                        : "La sesión no existe o ya estaba cerrada"
        );

        return ResponseEntity.ok(respuesta);
    }

    // Datos recibidos desde la solicitud
    public static class LoginRequest {

        private String documento;
        private String clave;

        public String getDocumento() {
            return documento;
        }

        public void setDocumento(String documento) {
            this.documento = documento;
        }

        public String getClave() {
            return clave;
        }

        public void setClave(String clave) {
            this.clave = clave;
        }
    }
}