package com.civicpulse.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bounded in-memory sliding-window rate limiter for failed authentication attempts.
 */
@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 10;
    private static final long WINDOW_SECONDS = 300L;
    private static final int MAX_TRACKED_KEYS = 5000;

    private final Map<String, Deque<Instant>> attemptsByKey = new ConcurrentHashMap<>();

    public boolean isBlocked(String key) {
        Deque<Instant> timestamps = attemptsByKey.get(key);
        if (timestamps == null) {
            return false;
        }
        Instant cutoff = Instant.now().minusSeconds(WINDOW_SECONDS);
        synchronized (timestamps) {
            pruneOld(timestamps, cutoff);
            return timestamps.size() >= MAX_ATTEMPTS;
        }
    }

    public void recordFailure(String key) {
        if (attemptsByKey.size() > MAX_TRACKED_KEYS) {
            attemptsByKey.clear();
        }
        Deque<Instant> timestamps = attemptsByKey.computeIfAbsent(key, k -> new ArrayDeque<>());
        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(WINDOW_SECONDS);
        synchronized (timestamps) {
            pruneOld(timestamps, cutoff);
            timestamps.addLast(now);
        }
    }

    public void clear(String key) {
        attemptsByKey.remove(key);
    }

    private void pruneOld(Deque<Instant> timestamps, Instant cutoff) {
        while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
            timestamps.pollFirst();
        }
    }
}
