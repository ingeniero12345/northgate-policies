package com.northgate.policies.common;

import org.springframework.http.HttpStatus;

/** Stable codes of the API contract. */
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST),
    AGENT_REQUIRED(HttpStatus.BAD_REQUEST),

    NOT_FOUND(HttpStatus.NOT_FOUND),
    QUOTE_NOT_FOUND(HttpStatus.NOT_FOUND),
    POLICY_NOT_FOUND(HttpStatus.NOT_FOUND),

    QUOTE_EXPIRED(HttpStatus.CONFLICT),
    QUOTE_ALREADY_ISSUED(HttpStatus.CONFLICT),
    QUOTE_START_DATE_PASSED(HttpStatus.CONFLICT),
    QUOTE_REVIEW_PENDING(HttpStatus.CONFLICT),
    QUOTE_REJECTED(HttpStatus.CONFLICT),
    QUOTE_NOT_PENDING_REVIEW(HttpStatus.CONFLICT),
    REVIEWER_IS_CREATOR(HttpStatus.CONFLICT),
    POLICY_CANCELLED(HttpStatus.CONFLICT),
    POLICY_EXPIRED(HttpStatus.CONFLICT),

    EFFECTIVE_DATE_OUT_OF_RANGE(HttpStatus.UNPROCESSABLE_CONTENT),
    CHANGE_OUT_OF_ORDER(HttpStatus.UNPROCESSABLE_CONTENT),
    INSURED_VALUE_UNCHANGED(HttpStatus.UNPROCESSABLE_CONTENT),

    HTTP_ERROR(HttpStatus.BAD_REQUEST),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
