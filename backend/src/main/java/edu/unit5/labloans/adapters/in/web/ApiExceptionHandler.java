package edu.unit5.labloans.adapters.in.web;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import edu.unit5.labloans.adapters.in.web.Dtos.ErrorResponse;
import edu.unit5.labloans.domain.exception.DomainException;

/**
 * Traduce errores a HTTP con cuerpo {code, message} (NFR-06). Nunca responde éxito si la
 * operación fue rechazada.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(DomainException.class)
    ResponseEntity<ErrorResponse> domain(DomainException e) {
        HttpStatus status = switch (e.code()) {
            case "VALIDATION" -> HttpStatus.BAD_REQUEST;
            case "NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "FORBIDDEN" -> HttpStatus.FORBIDDEN;
            default -> HttpStatus.CONFLICT;   // INVALID_TRANSITION, PERIOD_CONFLICT, UNIT_UNAVAILABLE, REQUESTER_BLOCKED
        };
        return body(status, e.code(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> invalidBody(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return body(HttpStatus.BAD_REQUEST, "VALIDATION", msg);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    ResponseEntity<ErrorResponse> badRequest(Exception e) {
        return body(HttpStatus.BAD_REQUEST, "VALIDATION", "Petición mal formada: revise campos, tipos y fechas ISO-8601");
    }

    /** Restricciones de la base: la anti-traslape (carrera entre aprobaciones) o código de unidad duplicado. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ErrorResponse> integrity(DataIntegrityViolationException e) {
        String detail = String.valueOf(e.getMostSpecificCause().getMessage());
        if (detail.contains("ex_loan_request_no_overlap")) {
            return body(HttpStatus.CONFLICT, "PERIOD_CONFLICT",
                    "El periodo se traslapa con otra solicitud aprobada o entregada");
        }
        if (detail.contains("uq_equipment_unit_code")) {
            return body(HttpStatus.CONFLICT, "DUPLICATE_CODE", "Ya existe una unidad con ese código");
        }
        log.warn("Violación de integridad no prevista: {}", detail);
        return body(HttpStatus.CONFLICT, "CONFLICT", "La operación entra en conflicto con datos existentes");
    }

    private static ResponseEntity<ErrorResponse> body(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(code, message));
    }
}
