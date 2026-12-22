package com.app.financeiro.shared.api;

import com.app.financeiro.shared.exceptions.DomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Tratamento global de exceções. Não expõe stack trace, SQL ou detalhes internos.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String field = ex.getBindingResult().getFieldErrors().stream()
            .findFirst()
            .map(error -> error.getField())
            .orElse("campo");
        return ResponseEntity.badRequest()
            .body(ApiResponse.fail("VALIDATION_ERROR", "Valor inválido em " + field));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.fail("INVALID_ARGUMENT", "Argumento inválido"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex) {
        log.error("Erro não tratado (correlation id será adicionado na Fase 7)", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiResponse.fail("INTERNAL_ERROR", "Não foi possível concluir a operação"));
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiResponse<Void>> handleDomain(DomainException ex) {
        HttpStatus status = switch (ex.getCode()) {
            case "EMAIL_ALREADY_USED" -> HttpStatus.CONFLICT;
            case "INVALID_CREDENTIALS", "INVALID_TOKEN", "UNAUTHORIZED",
                 "INVALID_WEBHOOK_SIGNATURE" -> HttpStatus.UNAUTHORIZED;
            case "TOO_MANY_ATTEMPTS" -> HttpStatus.TOO_MANY_REQUESTS;
            case "USER_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            default -> ex.getCode().endsWith("_NOT_FOUND") ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status)
            .body(ApiResponse.fail(ex.getCode(), ex.getMessage()));
    }
}
