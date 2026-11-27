package com.org.taskmanager.api;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.org.taskmanager.exception.FieldIssue;
import com.org.taskmanager.model.PagedResult;
import com.org.taskmanager.model.Task;

public class ApiResponse {
	private final int statusCode;
    private final Object body;

    public ApiResponse(int statusCode, Object body) {
        this.statusCode = statusCode;
        this.body = body;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public Object getBody() {
        return body;
    }

    /**
     * Serializes the status code and body into a JSON-style string without external libraries.
     */
    public String toJson() {
        return "{\"status\":" + statusCode + ",\"body\":" + serialize(body) + "}";
    }

    @Override
    public String toString() {
        return toJson();
    }

    // =========================================================================
    // ZERO-DEPENDENCY JSON SERIALIZER FOR PROJECT MODELS
    // =========================================================================

    private static String serialize(Object obj) {
        if (obj == null) {
            return "null";
        }
        if (obj instanceof String s) {
            return "\"" + escape(s) + "\"";
        }
        if (obj instanceof Number || obj instanceof Boolean) {
            return obj.toString();
        }
        if (obj instanceof Enum<?> e) {
            return "\"" + e.name() + "\"";
        }
        if (obj instanceof Task t) {
            return "{" +
                    "\"id\":" + t.getId() + "," +
                    "\"title\":" + serialize(t.getTitle()) + "," +
                    "\"description\":" + serialize(t.getDescription()) + "," +
                    "\"completed\":" + t.isCompleted() + "," +
                    "\"dueDate\":" + serialize(t.getDueDate() != null ? t.getDueDate().toString() : null) + "," +
                    "\"priority\":" + serialize(t.getPriority()) + "," +
                    "\"recurrence\":" + serialize(t.getRecurrence()) + "," +
                    "\"parentId\":" + serialize(t.getParentId()) +
                    "}";
        }
        if (obj instanceof ErrorBody eb) {
            return "{\"error\":" + serialize(eb.error()) + "}";
        }
        if (obj instanceof ErrorDetail ed) {
            return "{" +
                    "\"code\":" + serialize(ed.code()) + "," +
                    "\"message\":" + serialize(ed.message()) + "," +
                    "\"details\":" + serialize(ed.details()) +
                    "}";
        }
        if (obj instanceof FieldIssue fi) {
            return "{" +
                    "\"field\":" + serialize(fi.field()) + "," +
                    "\"issue\":" + serialize(fi.issue()) +
                    "}";
        }
        if (obj instanceof PagedResult<?> pr) {
            return "{" +
                    "\"items\":" + serialize(pr.items()) + "," +
                    "\"page\":" + pr.page() + "," +
                    "\"size\":" + pr.size() + "," +
                    "\"totalItems\":" + pr.totalItems() +
                    "}";
        }
        if (obj instanceof List<?> list) {
            return list.stream()
                    .map(ApiResponse::serialize)
                    .collect(Collectors.joining(",", "[", "]"));
        }
        if (obj instanceof Map<?, ?> map) {
            return map.entrySet().stream()
                    .map(e -> serialize(String.valueOf(e.getKey())) + ":" + serialize(e.getValue()))
                    .collect(Collectors.joining(",", "{", "}"));
        }
        return "\"" + escape(obj.toString()) + "\"";
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
