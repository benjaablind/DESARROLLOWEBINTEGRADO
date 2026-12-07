package com.utp.odontologia.controller;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.utp.odontologia.dto.EstadoDiagnostico;
import com.utp.odontologia.dto.RespuestaDiagnostico;
import com.utp.odontologia.dto.SolicitudDiagnostico;

import jakarta.validation.Valid;

/**
 * Diagnostico de la integracion frontend-backend (semana 16, Integrante 3).
 *
 * No toca ninguna regla de negocio: sirve para comprobar, con evidencia HTTP,
 * que la API responde, que la base de datos esta conectada, como viajan JSON,
 * importes y fechas, y como se ven los errores 400/401/403/404. Solo el
 * administrador puede usarlo (SecurityConfig).
 */
@RestController
@RequestMapping("/api/diagnostico")
public class DiagnosticoController {

    private static final String SERVICIO = "Sistema de Gestion Odontologica API";

    private final DataSource dataSource;
    private final Environment entorno;

    public DiagnosticoController(DataSource dataSource, Environment entorno) {
        this.dataSource = dataSource;
        this.entorno = entorno;
    }

    /**
     * GET /api/diagnostico/estado
     * 200 si la base responde; 503 si la API esta arriba pero la base no.
     */
    @GetMapping("/estado")
    public ResponseEntity<EstadoDiagnostico> estado() {
        EstadoDiagnostico.BaseDeDatos base = probarBaseDeDatos();
        boolean operativa = "CONECTADA".equals(base.estado());

        EstadoDiagnostico estado = new EstadoDiagnostico(
                operativa ? "OPERATIVO" : "DEGRADADO",
                SERVICIO,
                LocalDate.now(),
                ZoneId.systemDefault().getId(),
                perfilesActivos(),
                base);

        return ResponseEntity.status(operativa ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .body(estado);
    }

    /**
     * POST /api/diagnostico/validar
     * @Valid aplica las restricciones del record; si fallan, ApiExceptionHandler
     * responde 400 con codigo VALIDACION, y si el JSON o la fecha no se pueden
     * leer, 400 con codigo JSON_INVALIDO.
     */
    @PostMapping("/validar")
    public RespuestaDiagnostico validar(@Valid @RequestBody SolicitudDiagnostico solicitud) {
        return new RespuestaDiagnostico(
                "Datos recibidos y validados",
                solicitud.nombre().trim(),
                solicitud.monto(),
                solicitud.fecha(),
                solicitud.correo());
    }

    private EstadoDiagnostico.BaseDeDatos probarBaseDeDatos() {
        long inicio = System.nanoTime();
        try (Connection conexion = dataSource.getConnection()) {
            boolean valida = conexion.isValid(2);
            DatabaseMetaData datos = conexion.getMetaData();
            return new EstadoDiagnostico.BaseDeDatos(
                    valida ? "CONECTADA" : "SIN_CONEXION",
                    datos.getDatabaseProductName(),
                    datos.getDatabaseProductVersion(),
                    (System.nanoTime() - inicio) / 1_000_000);
        } catch (Exception e) {
            // Sin detalles internos en la respuesta: el motivo queda en el log del pool.
            return new EstadoDiagnostico.BaseDeDatos("SIN_CONEXION", null, null,
                    (System.nanoTime() - inicio) / 1_000_000);
        }
    }

    private List<String> perfilesActivos() {
        String[] activos = entorno.getActiveProfiles();
        return Arrays.asList(activos.length > 0 ? activos : entorno.getDefaultProfiles());
    }
}
