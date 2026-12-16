package com.sep.core_service.security;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 10;
    private static final long WINDOW_SECONDS = 300; // 5 minutes

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String key) {
        Deque<Instant> queue = attempts.get(key);
        if (queue == null) return false;
        synchronized (queue) {
            prune(queue);
            return queue.size() >= MAX_ATTEMPTS;
        }
    }

    public void recordFailure(String key) {
        Deque<Instant> queue = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (queue) {
            prune(queue);
            queue.addLast(Instant.now());
        }
    }

    public void reset(String key) {
        attempts.remove(key);
    }

    private void prune(Deque<Instant> queue) {
        Instant cutoff = Instant.now().minusSeconds(WINDOW_SECONDS);
        while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
            queue.pollFirst();
        }
    }
}
