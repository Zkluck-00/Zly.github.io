package com.zly.common;

import org.springframework.http.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(GlobalExceptionHandler.class);
    @ExceptionHandler(org.springframework.dao.DataAccessException.class)
    ResponseEntity<ApiError> database(org.springframework.dao.DataAccessException e, jakarta.servlet.http.HttpServletRequest request) {
        // Log the path, exception type and SQL state, never the request body, token or credentials.
        Throwable cause = e.getMostSpecificCause();
        String sqlState = cause instanceof java.sql.SQLException sql ? sql.getSQLState() : "n/a";
        LOG.error("Database operation failed: method={}, path={}, exception={}, SQLSTATE={}", request.getMethod(), request.getRequestURI(), e.getClass().getSimpleName(), sqlState);
        return ResponseEntity.status(500).body(ApiError.of(500, "DATABASE_ERROR", "No se pudo consultar la base de datos. Revisa la migración y los registros de Render.", Map.of()));
    }
    @ExceptionHandler(ApiException.class) ResponseEntity<ApiError> api(ApiException e) { return ResponseEntity.status(e.getStatus()).body(ApiError.of(e.getStatus().value(), e.getCode(), e.getMessage(), Map.of())); }
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ApiError> validation(MethodArgumentNotValidException e) {
        Map<String, String> fields = new LinkedHashMap<>(); e.getBindingResult().getFieldErrors().forEach(err -> fields.putIfAbsent(err.getField(), err.getDefaultMessage()));
        return ResponseEntity.badRequest().body(ApiError.of(400, "VALIDATION_ERROR", "Revisa los datos del formulario.", fields));
    }
    @ExceptionHandler(BadCredentialsException.class) ResponseEntity<ApiError> auth(BadCredentialsException e) { return ResponseEntity.status(401).body(ApiError.of(401, "INVALID_CREDENTIALS", "Correo o contraseña incorrectos.", Map.of())); }
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class) ResponseEntity<ApiError> conflict(Exception e) { return ResponseEntity.status(409).body(ApiError.of(409, "DATA_CONFLICT", "El registro entra en conflicto con datos existentes.", Map.of())); }
}
