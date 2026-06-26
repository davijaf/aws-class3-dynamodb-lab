package com.aws.class3.dynamo.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;

import java.util.Map;

@RestControllerAdvice
public class DynamoExceptionHandler {

    // Tabela/recurso inexistente (ex.: tabela em outra regiao ou nome errado)
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "Tabela/recurso nao encontrado no DynamoDB"));
    }

    // Demais erros do DynamoDB (ex.: 400 ValidationException, 403 AccessDenied)
    @ExceptionHandler(DynamoDbException.class)
    public ResponseEntity<Map<String, String>> handleDynamo(DynamoDbException ex) {
        int status = ex.statusCode() > 0 ? ex.statusCode() : 502;
        String detail = ex.awsErrorDetails() != null
                ? ex.awsErrorDetails().errorMessage()
                : ex.getMessage();
        return ResponseEntity.status(status)
                .body(Map.of("error", "Falha no DynamoDB: " + detail));
    }
}
