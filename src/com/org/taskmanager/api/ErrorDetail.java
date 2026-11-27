package com.org.taskmanager.api;

import java.util.List;

import com.org.taskmanager.exception.FieldIssue;

public record ErrorDetail(String code,
	    String message,
	    List<FieldIssue> details) {

}
