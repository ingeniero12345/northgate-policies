package com.northgate.policies.common;

import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** The single place where failures become the error format of the contract (NFR2). */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler
    ResponseEntity<Object> handleApi(ApiException ex, WebRequest request) {
        return respond(ex, ex.code(), ex.getMessage(), ex.failures(), request);
    }

    @ExceptionHandler
    ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        log.error("Unexpected failure", ex);
        return respond(ex, ErrorCode.INTERNAL_ERROR, "Something went wrong on our side. Please try again.",
                List.of(), request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var failures = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new FieldFailure(e.getField(), e.getDefaultMessage()))
                .sorted(Comparator.comparing(FieldFailure::field))
                .toList();
        return respond(ex, ErrorCode.VALIDATION_FAILED, "Some fields are not valid.", failures, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return respond(ex, ErrorCode.MALFORMED_REQUEST,
                "The request body is not valid JSON or has a value of the wrong type.", List.of(), request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String name = ex instanceof MethodArgumentTypeMismatchException m ? m.getName() : ex.getPropertyName();
        return respond(ex, ErrorCode.VALIDATION_FAILED, "Some fields are not valid.",
                List.of(new FieldFailure(name, "has a value that is not allowed")), request);
    }

    /** Everything Spring MVC detects by itself (unknown route, wrong method...) ends here. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        // Spring passes a null body for the failures it detects; the problem is inside the exception.
        if (body == null && ex instanceof ErrorResponse error) {
            body = error.getBody();
        }
        if (body instanceof ProblemDetail problem
                && (problem.getProperties() == null || !problem.getProperties().containsKey("code"))) {
            ErrorCode code = status.value() == HttpStatus.NOT_FOUND.value() ? ErrorCode.NOT_FOUND
                    : status.is5xxServerError() ? ErrorCode.INTERNAL_ERROR : ErrorCode.HTTP_ERROR;
            problem.setProperty("code", code);
        }
        return super.handleExceptionInternal(ex, body, headers, status, request);
    }

    private ResponseEntity<Object> respond(Exception ex, ErrorCode code, String detail,
            List<FieldFailure> failures, WebRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.status(), detail);
        problem.setProperty("code", code);
        if (!failures.isEmpty()) {
            problem.setProperty("errors", failures);
        }
        return handleExceptionInternal(ex, problem, new HttpHeaders(), code.status(), request);
    }
}
