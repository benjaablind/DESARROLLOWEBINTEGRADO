package com.utp.odontologia.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Eco tipado de una solicitud valida: Jackson la vuelve a serializar a JSON. */
public record RespuestaDiagnostico(
        String mensaje,
        String nombre,
        BigDecimal monto,
        LocalDate fecha,
        String correo) {
}
