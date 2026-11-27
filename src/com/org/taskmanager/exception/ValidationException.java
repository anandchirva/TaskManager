package com.org.taskmanager.exception;

import java.util.List;

public class ValidationException extends APIException {
    public ValidationException(List<FieldIssue> details) {
        super(400, "VALIDATION_ERROR", "Validation failed", details);
    }
}
