package com.utp.odontologia.exception;

import java.time.format.DateTimeParseException;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.utp.odontologia.dto.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

/**
 * Manejo centralizado de errores para toda la API.
 * Evita repetir try-catch en cada controlador y garantiza una respuesta JSON uniforme.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** 404: el recurso solicitado no existe. */
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> noEncontrado(RecursoNoEncontradoException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    /** 400: se incumple una regla de negocio. */
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorResponse> reglaNegocio(ReglaNegocioException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.BAD_REQUEST, "REGLA_NEGOCIO", ex.getMessage(), request);
    }

    /** 400: fallo una validacion declarada en el DTO. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validaciones(MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        String mensaje = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        return construir(HttpStatus.BAD_REQUEST, "VALIDACION", mensaje, request);
    }

    /** 400: fallo una validacion sobre parametros sueltos del controlador. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> violaciones(ConstraintViolationException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.BAD_REQUEST, "VALIDACION", ex.getMessage(), request);
    }

    /**
     * 400: el cuerpo no es JSON valido o un campo tiene el tipo incorrecto.
     * Las fechas son el caso mas comun (semana 16): LocalDate solo acepta ISO
     * yyyy-MM-dd, asi que "01/10/2026" llega aqui con un mensaje especifico.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> jsonInvalido(HttpMessageNotReadableException ex,
            HttpServletRequest request) {
        String mensaje = esErrorDeFecha(ex)
                ? "Una fecha no tiene el formato esperado: use yyyy-MM-dd (por ejemplo 2026-10-01)"
                : "El cuerpo de la solicitud no es un JSON valido o contiene tipos incorrectos";
        return construir(HttpStatus.BAD_REQUEST, "JSON_INVALIDO", mensaje, request);
    }

    private static boolean esErrorDeFecha(Throwable ex) {
        for (Throwable causa = ex; causa != null; causa = causa.getCause()) {
            if (causa instanceof DateTimeParseException) {
                return true;
            }
            String texto = causa.getMessage();
            if (texto != null && texto.contains("java.time.")) {
                return true;
            }
        }
        return false;
    }

    /** 400: un parametro de ruta o de consulta tiene un valor invalido. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> tipoInvalido(MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.BAD_REQUEST,
                "El parametro '" + ex.getName() + "' tiene un valor invalido: " + ex.getValue(),
                request);
    }

    /** 400: falta un parametro obligatorio de consulta. */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> parametroFaltante(
            MissingServletRequestParameterException ex, HttpServletRequest request) {
        return construir(HttpStatus.BAD_REQUEST,
                "Falta el parametro obligatorio '" + ex.getParameterName() + "'", request);
    }

    /** 400: el archivo subido supera el tamano permitido. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> archivoMuyGrande(MaxUploadSizeExceededException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.BAD_REQUEST,
                "El archivo supera el tamano maximo permitido", request);
    }

    /**
     * 409: la base de datos rechazo la operacion por integridad referencial o
     * por un valor unico repetido. El caso tipico es eliminar un paciente que
     * todavia tiene citas, tratamientos o pagos: con la persistencia en memoria
     * se borraba y quedaban registros huerfanos; las claves foraneas lo impiden.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> conflictoDeIntegridad(DataIntegrityViolationException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.CONFLICT,
                "La operacion no se puede completar porque el registro esta relacionado con otros datos",
                request);
    }

    /**
     * 403 en el login: la contrasena es correcta pero el usuario fue dado de
     * baja. Solo se informa despues de validar la clave (ver SecurityConfig).
     */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse> usuarioInactivo(DisabledException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.FORBIDDEN, "El usuario esta inactivo", request);
    }

    /**
     * 401 en el login: usuario inexistente o contrasena incorrecta. El mismo
     * mensaje para ambos casos, para no revelar que nombres de usuario existen.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> credencialesInvalidas(AuthenticationException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.UNAUTHORIZED, "Usuario o contrasena incorrectos", request);
    }

    /**
     * 403 dentro del controlador: lo lanza @PreAuthorize. Se declara aqui para que
     * el manejador generico de abajo no lo convierta en un 500.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> accesoDenegado(AccessDeniedException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.FORBIDDEN,
                "No tiene permisos para realizar esta accion", request);
    }

    /** 404: la URL no corresponde a ningun endpoint (ruta mal escrita, semana 16). */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> rutaInexistente(NoResourceFoundException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.NOT_FOUND,
                "No existe el endpoint " + request.getMethod() + " " + request.getRequestURI(),
                request);
    }

    /** 405: la ruta existe pero no admite ese metodo HTTP (por ejemplo GET donde va POST). */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> metodoNoPermitido(HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.METHOD_NOT_ALLOWED,
                "El metodo " + ex.getMethod() + " no esta permitido en " + request.getRequestURI(),
                request);
    }

    /** 415: el cuerpo no se envio como application/json (u otro formato admitido). */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> tipoDeContenido(HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "El tipo de contenido " + ex.getContentType() + " no esta soportado", request);
    }

    /**
     * Cualquier otra excepcion. Las estandar de Spring MVC (406, 413...) ya traen
     * su codigo HTTP: se respeta y solo se uniforma el cuerpo. El resto es un 500:
     * se registra completo en el log del servidor, pero al cliente solo llega un
     * mensaje generico, nunca trazas, SQL ni datos internos.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> errorInterno(Exception ex, HttpServletRequest request) {
        if (ex instanceof org.springframework.web.ErrorResponse deSpring) {
            HttpStatusCode estado = deSpring.getStatusCode();
            String detalle = deSpring.getBody().getDetail();
            return construir(estado.value(),
                    detalle != null ? detalle : "La solicitud no se pudo procesar", request);
        }
        LOG.error("Error no controlado en {} {}", request.getMethod(), request.getRequestURI(), ex);
        return construir(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrio un error interno en el servidor", request);
    }

    private ResponseEntity<ErrorResponse> construir(HttpStatus estado, String mensaje,
            HttpServletRequest request) {
        return construir(estado.value(), mensaje, request);
    }

    private ResponseEntity<ErrorResponse> construir(HttpStatus estado, String codigo,
            String mensaje, HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse(estado.value(), codigo, mensaje,
                request.getRequestURI());
        return ResponseEntity.status(estado).body(error);
    }

    private ResponseEntity<ErrorResponse> construir(int estado, String mensaje,
            HttpServletRequest request) {
        ErrorResponse error = new ErrorResponse(estado, mensaje, request.getRequestURI());
        return ResponseEntity.status(estado).body(error);
    }
}
