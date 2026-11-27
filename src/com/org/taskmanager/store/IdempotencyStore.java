package com.org.taskmanager.store;

import java.util.HashMap;
import java.util.Map;

public class IdempotencyStore {

    private static IdempotencyStore instance;
    private final Map<String, IdempotencyRecord> records = new HashMap<>();

    private IdempotencyStore() {}

    public static synchronized IdempotencyStore getInstance() {
        if (instance == null) {
            instance = new IdempotencyStore();
        }
        return instance;
    }

    public synchronized IdempotencyRecord get(String key) {
        return records.get(key);
    }

    public synchronized void put(String key, String fingerprint, Object responseData) {
        records.put(key, new IdempotencyRecord(fingerprint, responseData));
    }

    public synchronized void clear() {
        records.clear();
    }
}
