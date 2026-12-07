package com.atmcloud.service;

import com.atmcloud.model.Cliente;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class SesionService {

    private static final long TIEMPO_INACTIVIDAD = 180;

    private final ConcurrentMap<String, SesionInterna> sesiones =
            new ConcurrentHashMap<>();

    // Crear una sesión después de autenticar al cliente
    public synchronized SesionInfo crearSesion(Cliente cliente) {

        String sessionId = UUID.randomUUID().toString();
        LocalDateTime ahora = LocalDateTime.now();

        SesionInterna sesion = new SesionInterna(
                sessionId,
                cliente.getId(),
                cliente.getDocumento(),
                cliente.getNombre(),
                ahora
        );

        sesiones.put(sessionId, sesion);

        return convertirInfo(sesion);
    }

    // Validar la sesión y actualizar su última actividad
    public synchronized SesionInfo validarYActualizar(String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            return null;
        }

        SesionInterna sesion = sesiones.get(sessionId);

        if (sesion == null) {
            return null;
        }

        LocalDateTime ahora = LocalDateTime.now();

        LocalDateTime limite = sesion.getUltimaActividad()
                .plusSeconds(TIEMPO_INACTIVIDAD);

        // Si pasaron 180 segundos, cerrar la sesión
        if (!ahora.isBefore(limite)) {
            sesiones.remove(sessionId);
            return null;
        }

        // Actualizar la última actividad
        sesion.setUltimaActividad(ahora);

        return convertirInfo(sesion);
    }

    // Cerrar sesión manualmente
    public synchronized boolean cerrarSesion(String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            return false;
        }

        return sesiones.remove(sessionId) != null;
    }

    // Convertir la sesión interna en información segura
    private SesionInfo convertirInfo(SesionInterna sesion) {

        LocalDateTime expiracion = sesion.getUltimaActividad()
                .plusSeconds(TIEMPO_INACTIVIDAD);

        return new SesionInfo(
                sesion.getSessionId(),
                sesion.getClienteId(),
                sesion.getDocumento(),
                sesion.getNombre(),
                sesion.getUltimaActividad(),
                expiracion
        );
    }

    // Información de la sesión que pueden utilizar los controladores
    public static class SesionInfo {

        private final String sessionId;
        private final Long clienteId;
        private final String documento;
        private final String nombre;
        private final LocalDateTime ultimaActividad;
        private final LocalDateTime expiraEn;

        public SesionInfo(
                String sessionId,
                Long clienteId,
                String documento,
                String nombre,
                LocalDateTime ultimaActividad,
                LocalDateTime expiraEn) {

            this.sessionId = sessionId;
            this.clienteId = clienteId;
            this.documento = documento;
            this.nombre = nombre;
            this.ultimaActividad = ultimaActividad;
            this.expiraEn = expiraEn;
        }

        public String getSessionId() {
            return sessionId;
        }

        public Long getClienteId() {
            return clienteId;
        }

        public String getDocumento() {
            return documento;
        }

        public String getNombre() {
            return nombre;
        }

        public LocalDateTime getUltimaActividad() {
            return ultimaActividad;
        }

        public LocalDateTime getExpiraEn() {
            return expiraEn;
        }
    }

    // Representación interna de una sesión activa
    private static class SesionInterna {

        private final String sessionId;
        private final Long clienteId;
        private final String documento;
        private final String nombre;
        private LocalDateTime ultimaActividad;

        public SesionInterna(
                String sessionId,
                Long clienteId,
                String documento,
                String nombre,
                LocalDateTime ultimaActividad) {

            this.sessionId = sessionId;
            this.clienteId = clienteId;
            this.documento = documento;
            this.nombre = nombre;
            this.ultimaActividad = ultimaActividad;
        }

        public String getSessionId() {
            return sessionId;
        }

        public Long getClienteId() {
            return clienteId;
        }

        public String getDocumento() {
            return documento;
        }

        public String getNombre() {
            return nombre;
        }

        public LocalDateTime getUltimaActividad() {
            return ultimaActividad;
        }

        public void setUltimaActividad(LocalDateTime ultimaActividad) {
            this.ultimaActividad = ultimaActividad;
        }
    }
}