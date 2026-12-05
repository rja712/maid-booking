package com.maidbooking.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.maidbooking.model.response.ErrorResponse;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.convert.ConversionFailedException;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(InvalidRequestException exception) {
        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse(exception.getMessage()));
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException exception) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(exception.getMessage()));
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflict(ConflictException exception) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(exception.getMessage()));
    }

    @ExceptionHandler(LockBusyException.class)
    public ResponseEntity<ErrorResponse> handleLockBusy(LockBusyException exception) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(exception.getMessage()));
    }

    @ExceptionHandler(LockUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleLockUnavailable(LockUnavailableException exception) {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponse(exception.getMessage()));
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleRowLockBusy(PessimisticLockingFailureException exception) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("the record is being updated by another request, please try again"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataConflict(DataIntegrityViolationException exception) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("request conflicts with existing data, please try again"));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> handleMissingHeader(MissingRequestHeaderException exception) {
        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse(exception.getHeaderName() + " header is required"));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleValidationFailure(BindException exception) {

        String message = exception.getAllErrors()
                .stream()
                .map(this::messageOf)
                .collect(Collectors.joining(", "));

        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse(message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException exception) {

        String message = "request body is not valid JSON";

        if (exception.getCause() instanceof InvalidFormatException invalidFormat) {
            String field = invalidFormat.getPath()
                    .stream()
                    .map(JsonMappingException.Reference::getFieldName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("."));
            message = invalidValueMessage(field, invalidFormat.getValue(), invalidFormat.getTargetType());
        }

        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse(message));
    }

    private String messageOf(ObjectError error) {

        boolean isWrongType = error instanceof FieldError fieldError && fieldError.contains(TypeMismatchException.class);
        if (!isWrongType) {
            return error.getDefaultMessage();
        }

        FieldError fieldError = (FieldError) error;
        TypeMismatchException typeMismatch = fieldError.unwrap(TypeMismatchException.class);
        Class<?> requiredType = typeMismatch.getRequiredType();

        if (typeMismatch.getCause() instanceof ConversionFailedException conversionFailure) {
            TypeDescriptor targetType = conversionFailure.getTargetType();
            TypeDescriptor elementType = targetType.getElementTypeDescriptor();
            requiredType = elementType == null ? targetType.getType() : elementType.getType();
        }

        return invalidValueMessage(fieldError.getField(), fieldError.getRejectedValue(), requiredType);
    }

    private String invalidValueMessage(String field, Object value, Class<?> requiredType) {

        String message = field + " has an invalid value " + value;

        boolean isEnum = requiredType != null && requiredType.isEnum();
        if (isEnum) {
            message = message + ", allowed values are " + Arrays.toString(requiredType.getEnumConstants());
        }

        return message;
    }
}
