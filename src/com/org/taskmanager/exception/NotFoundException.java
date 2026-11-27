package com.org.taskmanager.exception;

public class NotFoundException extends APIException {
    public NotFoundException(String message) {
        super(404, "NOT_FOUND", message);
    }
}