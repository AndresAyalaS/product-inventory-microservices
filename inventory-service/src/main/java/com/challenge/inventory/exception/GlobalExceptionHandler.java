package com.challenge.inventory.exception;

import com.challenge.inventory.jsonapi.JsonApiError;
import com.challenge.inventory.jsonapi.JsonApiErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InventoryNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public JsonApiErrorResponse inventoryNotFound(InventoryNotFoundException ex) {
        return new JsonApiErrorResponse(List.of(
                new JsonApiError("404", "Not Found", ex.getMessage())
        ));
    }

    @ExceptionHandler(ProductNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public JsonApiErrorResponse productNotFound(ProductNotFoundException ex) {
        return new JsonApiErrorResponse(List.of(
                new JsonApiError("404", "Not Found", ex.getMessage())
        ));
    }

    @ExceptionHandler(InsufficientInventoryException.class)
    public ResponseEntity<JsonApiErrorResponse> insufficientInventory(InsufficientInventoryException ex) {
        return ResponseEntity.status(422).body(new JsonApiErrorResponse(List.of(
                new JsonApiError("422", "Unprocessable Entity", ex.getMessage())
        )));
    }

    @ExceptionHandler(ProductServiceCommunicationException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public JsonApiErrorResponse productServiceCommunication(ProductServiceCommunicationException ex) {
        return new JsonApiErrorResponse(List.of(
                new JsonApiError("502", "Bad Gateway", ex.getMessage())
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public JsonApiErrorResponse handleValidation(MethodArgumentNotValidException ex) {
        List<JsonApiError> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> new JsonApiError("400", "Bad Request", fe.getDefaultMessage()))
            .toList();
        if (errors.isEmpty()) {
            errors = List.of(new JsonApiError("400", "Bad Request", "Validation error"));
        }
        return new JsonApiErrorResponse(errors);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public JsonApiErrorResponse handleGeneral(Exception ex) {
        log.error("Unhandled exception", ex);
        return new JsonApiErrorResponse(List.of(
            new JsonApiError("500", "Internal Server Error", "Unexpected internal error")
        ));
    }
}
