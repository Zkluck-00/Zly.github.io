package com.zly.common;

import org.springframework.http.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ApiException.class) ResponseEntity<ApiError> api(ApiException e) { return ResponseEntity.status(e.getStatus()).body(ApiError.of(e.getStatus().value(), e.getCode(), e.getMessage(), Map.of())); }
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ApiError> validation(MethodArgumentNotValidException e) {
        Map<String, String> fields = new LinkedHashMap<>(); e.getBindingResult().getFieldErrors().forEach(err -> fields.putIfAbsent(err.getField(), err.getDefaultMessage()));
        return ResponseEntity.badRequest().body(ApiError.of(400, "VALIDATION_ERROR", "Revisa los datos del formulario.", fields));
    }
    @ExceptionHandler(BadCredentialsException.class) ResponseEntity<ApiError> auth(BadCredentialsException e) { return ResponseEntity.status(401).body(ApiError.of(401, "INVALID_CREDENTIALS", "Correo o contraseña incorrectos.", Map.of())); }
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class) ResponseEntity<ApiError> conflict(Exception e) { return ResponseEntity.status(409).body(ApiError.of(409, "DATA_CONFLICT", "El registro entra en conflicto con datos existentes.", Map.of())); }
}
