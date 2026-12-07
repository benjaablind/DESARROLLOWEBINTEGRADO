package com.utp.odontologia.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Estado de la API y de su base de datos (semana 16).
 * La fecha viaja como ISO yyyy-MM-dd, el mismo contrato que usan los DTO del sistema.
 */
public record EstadoDiagnostico(
        String estado,
        String servicio,
        LocalDate fecha,
        String zonaHoraria,
        List<String> perfiles,
        BaseDeDatos baseDeDatos) {

    /** Resultado de abrir una conexion real contra la base configurada. */
    public record BaseDeDatos(
            String estado,
            String motor,
            String version,
            long latenciaMs) {
    }
}
