package com.org.taskmanager.exception;

import java.util.Collections;
import java.util.List;

import com.org.taskmanager.api.ApiResponse;
import com.org.taskmanager.api.ErrorBody;
import com.org.taskmanager.api.ErrorDetail;

public class ErrorResponseFactory {

    private ErrorResponseFactory() {}

    public static ApiResponse from(APIException e) {
        ErrorBody body = new ErrorBody(
            new ErrorDetail(e.getErrorCode(), e.getMessage(), e.getDetails())
        );
        return new ApiResponse(e.getStatusCode(), body);
    }

    public static ApiResponse fromUnexpected(Exception e) {
        ErrorBody body = new ErrorBody(
            new ErrorDetail("INTERNAL_ERROR", "An unexpected error occurred", Collections.emptyList())
        );
        return new ApiResponse(500, body);
    }
}

