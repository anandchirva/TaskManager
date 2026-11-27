package com.org.taskmanager.store;

public record IdempotencyRecord(
	    String fingerprint,
	    Object responseData
) {}
