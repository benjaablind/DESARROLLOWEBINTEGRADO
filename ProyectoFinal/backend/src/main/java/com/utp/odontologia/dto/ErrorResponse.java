package com.utp.odontologia.dto;

import java.time.LocalDateTime;

/**
 * Estructura JSON uniforme para todos los errores de la API.
 * Acordada por el equipo para que el frontend maneje los errores de una sola forma.
 *
 * Desde la semana 16 incluye un codigo estable (VALIDACION, JSON_INVALIDO,
 * NO_ENCONTRADO...). El mensaje puede cambiar de redaccion; el codigo no, asi que
 * es lo que conviene usar para decidir en el frontend o al diagnosticar una falla.
 */
public class ErrorResponse {

    private final int estado;
    private final String codigo;
    private final String mensaje;
    private final String ruta;
    private final LocalDateTime fechaHora;

    public ErrorResponse(int estado, String mensaje, String ruta) {
        this(estado, codigoPorEstado(estado), mensaje, ruta);
    }

    public ErrorResponse(int estado, String codigo, String mensaje, String ruta) {
        this.estado = estado;
        this.codigo = codigo;
        this.mensaje = mensaje;
        this.ruta = ruta;
        this.fechaHora = LocalDateTime.now();
    }

    /** Codigo por defecto cuando el manejador no indica uno mas especifico. */
    static String codigoPorEstado(int estado) {
        return switch (estado) {
            case 400 -> "SOLICITUD_INVALIDA";
            case 401 -> "NO_AUTENTICADO";
            case 403 -> "SIN_PERMISO";
            case 404 -> "NO_ENCONTRADO";
            case 405 -> "METODO_NO_PERMITIDO";
            case 409 -> "CONFLICTO";
            case 415 -> "TIPO_DE_CONTENIDO_NO_SOPORTADO";
            default -> estado >= 500 ? "ERROR_INTERNO" : "ERROR";
        };
    }

    public int getEstado() {
        return estado;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public String getRuta() {
        return ruta;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }
}
