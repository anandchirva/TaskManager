package com.org.taskmanager.ai;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SimpleJson {
	
	private static final Pattern PAIR_PATTERN =
            Pattern.compile("\"([^\"]+)\"\\s*:\\s*(?:\"((?:\\\\.|[^\"])*)\"|null)");

    private SimpleJson() {}
    
    public static Map<String, String> parseObject(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Empty JSON input");
        }

        String trimmed = raw.trim();
        // Strip optional ```json ... ``` markdown fences
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline != -1 && lastFence > firstNewline) {
                trimmed = trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }

        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            throw new IllegalArgumentException("Input is not a valid JSON object");
        }

        Map<String, String> result = new HashMap<>();
        Matcher matcher = PAIR_PATTERN.matcher(trimmed);
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = matcher.group(2);
            if (value != null) {
                value = value.replace("\\\"", "\"").replace("\\n", "\n").replace("\\\\", "\\");
            }
            result.put(key, value);
        }

        if (result.isEmpty() && !trimmed.equals("{}")) {
            throw new IllegalArgumentException("Could not extract any key-value pairs from JSON");
        }
        return result;
    }
}
