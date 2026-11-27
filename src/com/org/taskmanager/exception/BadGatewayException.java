package com.org.taskmanager.exception;

public class BadGatewayException extends APIException {
	public BadGatewayException(String message) {
        super(502, "BAD_GATEWAY", message);
    }
}
