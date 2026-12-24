package com.northgate.policies.common;

import java.util.List;

/** A business rule or validation failure that the agent can understand and act on. */
public class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final List<FieldFailure> failures;

    public ApiException(ErrorCode code, String message) {
        this(code, message, List.of());
    }

    private ApiException(ErrorCode code, String message, List<FieldFailure> failures) {
        super(message);
        this.code = code;
        this.failures = failures;
    }

    public static ApiException invalidField(String field, String message) {
        return new ApiException(ErrorCode.VALIDATION_FAILED, "Some fields are not valid.",
                List.of(new FieldFailure(field, message)));
    }

    public ErrorCode code() {
        return code;
    }

    public List<FieldFailure> failures() {
        return failures;
    }
}
