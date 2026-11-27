package com.org.taskmanager.exception;


import java.util.Collections;
import java.util.List;

public abstract class APIException extends RuntimeException {
    private final int statusCode;
    private final String errorCode;
    private final List<FieldIssue> details;

    protected APIException(int statusCode, String errorCode, String message) {
        this(statusCode, errorCode, message, Collections.emptyList());
    }

    protected APIException(int statusCode, String errorCode, String message, List<FieldIssue> details) {
        super(message);
        this.statusCode = statusCode;
        this.errorCode = errorCode;
        this.details = details == null ? Collections.emptyList() : List.copyOf(details);
    }

    public int getStatusCode() { return statusCode; }
    public String getErrorCode() { return errorCode; }
    public List<FieldIssue> getDetails() { return details; }
}

