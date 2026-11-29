package com.foodrescue.util;

import java.util.HashMap;
import java.util.Map;

/** Pembuat ID otomatis, contoh: DON-001, REQ-002. */
public class IdGenerator {
    private static final Map<String, Integer> counter = new HashMap<>();

    public static String next(String prefix) {
        int n = counter.getOrDefault(prefix, 0) + 1;
        counter.put(prefix, n);
        return String.format("%s-%03d", prefix, n);
    }
}
