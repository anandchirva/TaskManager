package com.org.taskmanager.exception;

public class ConflictException extends APIException {
	public ConflictException(String message) {
        super(422, "CONFLICT", message);
    }
}
