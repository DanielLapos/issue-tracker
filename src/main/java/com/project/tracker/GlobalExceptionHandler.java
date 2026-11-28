package com.project.tracker;

import org.hibernate.exception.ConstraintViolationException;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final String DUPLICATE_PROJECT_NAME_CONSTRAINT = "projects_name_key";
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private ProblemDetail createProblemDetail(HttpStatus status, String detail, String title) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, detail);
        problemDetail.setTitle(title);
        return problemDetail;
    }

    private ConstraintViolationException getConstraintViolationException(DataIntegrityViolationException exception) {
        Throwable error = exception;
        while (error != null) {
            if (error instanceof ConstraintViolationException excp) {
                return excp;
            }
            error = error.getCause();
        }
        return null;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        ConstraintViolationException error = getConstraintViolationException(exception);
        if (error != null && Objects.equals(error.getConstraintName(), DUPLICATE_PROJECT_NAME_CONSTRAINT)) {
            return createProblemDetail(HttpStatus.CONFLICT, "project with this name already exists", "Project name conflict");
        } else {
            logger.error("Unhandled data integrity violation", exception);
            return createProblemDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Unhandled data integrity violation", "database error");
        }

    }

    public record FieldValidationError(String field, String message) {
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problemDetail = ex.getBody();
        List<FieldValidationError> list = new ArrayList<>();
        for (FieldError exc : ex.getBindingResult().getFieldErrors()) {
            FieldValidationError error = new FieldValidationError(exc.getField(), exc.getDefaultMessage());
            list.add(error);
        }
        problemDetail.setProperty("errors", list);
        return handleExceptionInternal(ex, problemDetail, headers, status, request);
    }
}
