package com.utp.odontologia.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Contrato de entrada del diagnostico de integracion (semana 16).
 * Reune los tipos que mas fallan entre Angular y Spring: texto, importe
 * (BigDecimal, nunca double) y fecha calendario (LocalDate en ISO yyyy-MM-dd).
 * El correo es opcional: solo se valida su formato cuando viene (reto 13.2).
 */
public record SolicitudDiagnostico(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 3, max = 120, message = "El nombre debe tener entre 3 y 120 caracteres")
        String nombre,

        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01", message = "El monto debe ser mayor o igual a 0.01")
        @Digits(integer = 10, fraction = 2, message = "El monto admite hasta 2 decimales")
        BigDecimal monto,

        @NotNull(message = "La fecha es obligatoria")
        @PastOrPresent(message = "La fecha no puede ser futura")
        LocalDate fecha,

        @Email(message = "El correo no tiene un formato valido")
        String correo) {
}
