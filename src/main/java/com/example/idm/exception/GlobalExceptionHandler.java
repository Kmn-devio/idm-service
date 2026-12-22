package com.example.idm.exception;

import java.time.Instant;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.UnsupportedMediaTypeStatusException;
import reactor.core.publisher.Mono;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String UNEXPECTED_ERROR_MESSAGE = "Unexpected error";
    private static final String UNSUPPORTED_MEDIA_TYPE_MESSAGE = "Content type must be application/json";

    @ExceptionHandler(ProductNotFoundException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleNotFound(ProductNotFoundException ex,
            ServerWebExchange exchange) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), exchange);
    }

    @ExceptionHandler(ProductAlreadyExistsException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleAlreadyExists(ProductAlreadyExistsException ex,
            ServerWebExchange exchange) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), exchange);
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleValidation(WebExchangeBindException ex,
            ServerWebExchange exchange) {
        // Sorted so the message is always the same for the same errors
        String message = ex.getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .sorted()
                .collect(Collectors.joining(", "));
        return buildResponse(HttpStatus.BAD_REQUEST, message, exchange);
    }

    // The default message would show the name of an internal class
    @ExceptionHandler(UnsupportedMediaTypeStatusException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleUnsupportedMediaType(ServerWebExchange exchange) {
        return buildResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, UNSUPPORTED_MEDIA_TYPE_MESSAGE, exchange);
    }

    // Framework errors such as invalid JSON or an id that is not a number
    @ExceptionHandler(ResponseStatusException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleResponseStatus(ResponseStatusException ex,
            ServerWebExchange exchange) {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        String message = Optional.ofNullable(ex.getReason()).orElse(status.getReasonPhrase());
        return buildResponse(status, message, exchange);
    }

    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ErrorResponse>> handleUnexpected(Exception ex, ServerWebExchange exchange) {
        LOGGER.error("Unexpected error on {}", exchange.getRequest().getPath(), ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, UNEXPECTED_ERROR_MESSAGE, exchange);
    }

    private Mono<ResponseEntity<ErrorResponse>> buildResponse(HttpStatus status, String message,
            ServerWebExchange exchange) {
        ErrorResponse body = new ErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(), message,
                exchange.getRequest().getPath().value());
        return Mono.just(ResponseEntity.status(status).body(body));
    }
}
