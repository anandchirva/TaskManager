package com.org.taskmanager.exception;

public class ServiceUnavailableException extends APIException{
	public ServiceUnavailableException(String message) {
        super(503, "SERVICE_UNAVAILABLE", message);
    }
}
