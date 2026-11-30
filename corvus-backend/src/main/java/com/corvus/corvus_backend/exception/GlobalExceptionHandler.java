package com.corvus.corvus_backend.exception;

import com.corvus.corvus_backend.dto.ApiResponse;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.BindException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Convierte las excepciones de la API en {@code {success: false, message}} con su código
 * HTTP.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Errores de negocio de los servicios; usa su código y su motivo.
     *
     * @param ex excepción lanzada
     * @return la respuesta de error
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Void>> handleStatus(ResponseStatusException ex) {
        if (ex.getStatusCode().is5xxServerError()) {
            log.error(ex.getReason(), ex);
        }
        return error(ex.getStatusCode(), ex.getReason());
    }

    /**
     * Datos que no pasan las validaciones.
     *
     * @param ex errores de los campos
     * @return 400 con los mensajes de cada campo
     */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(BindException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.isBindingFailure()
                        ? "El campo '" + fe.getField() + "' no es válido" // ej. price = "abc"
                        : fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * JSON mal escrito o con tipos incorrectos.
     *
     * @param ex excepción lanzada
     * @return 400
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadable(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, "Cuerpo de la petición inválido");
    }

    /**
     * {@code Content-Type} no admitido.
     *
     * @param ex excepción lanzada
     * @return 415
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de contenido no soportado");
    }

    /**
     * Parámetro con un tipo incorrecto, por ejemplo un id con letras.
     *
     * @param ex excepción lanzada
     * @return 400
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return error(HttpStatus.BAD_REQUEST, "Parámetro inválido: " + ex.getName());
    }

    /**
     * La base de datos rechazó la operación.
     *
     * @param ex excepción lanzada
     * @return 409
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleIntegrity(DataIntegrityViolationException ex) {
        return error(HttpStatus.CONFLICT,
                "La operación no se pudo completar porque hay datos relacionados o repetidos");
    }

    /**
     * Archivo o petición demasiado grande.
     *
     * @param ex excepción lanzada
     * @return 413
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleTooLarge(MaxUploadSizeExceededException ex) {
        return error(HttpStatus.PAYLOAD_TOO_LARGE, "Cada imagen puede pesar máximo 5 MB");
    }

    /**
     * Formulario multipart incompleto o mal formado.
     *
     * @param ex excepción lanzada
     * @return 400
     */
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ApiResponse<Void>> handleMultipart(MultipartException ex) {
        return error(HttpStatus.BAD_REQUEST, "El formulario enviado no es válido");
    }

    /**
     * Sin conexión con la base de datos, al abrir la transacción o durante una consulta.
     *
     * @param ex excepción lanzada
     * @return 500 con un mensaje claro
     */
    @ExceptionHandler({CannotCreateTransactionException.class, DataAccessResourceFailureException.class})
    public ResponseEntity<ApiResponse<Void>> handleDatabaseDown(Exception ex) {
        log.error("Database unavailable", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR,
                "No se pudo conectar con la base de datos. Intenta más tarde");
    }

    /**
     * La ruta no existe.
     *
     * @param ex excepción lanzada
     * @return 404
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(NoResourceFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "Ruta no encontrada");
    }

    /**
     * Método HTTP no admitido en la ruta.
     *
     * @param ex excepción lanzada
     * @return 405
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethod(HttpRequestMethodNotSupportedException ex) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "Método no permitido");
    }

    /**
     * Cualquier otra excepción. Las de Spring conservan su código; el resto se anota en el log
     * y no expone detalles.
     *
     * @param ex excepción lanzada
     * @return la respuesta de error
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
        // Excepciones de Spring que ya traen su código (ej. 406): no son un 500
        if (ex instanceof ErrorResponse response) {
            return error(response.getStatusCode(), "La petición no es válida");
        }
        log.error("Unexpected error", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    // Content-Type fijo: el error sale en JSON aunque el cliente pida otro formato en "Accept"
    private ResponseEntity<ApiResponse<Void>> error(HttpStatusCode status, String message) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(ApiResponse.error(message));
    }
}