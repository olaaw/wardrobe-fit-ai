package com.olaaw.wardrobefit.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple sliding-window rate limiter protecting the AI Vision endpoint from abuse.
 */
@Component
public class VisionRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(10);
    private static final int CLEANUP_THRESHOLD = 256;

    private final int maxRequestsPerWindow;
    private final ConcurrentHashMap<String, Deque<Instant>> requestsByKey = new ConcurrentHashMap<>();

    public VisionRateLimiter(@Value("${wardrobe.vision.rate-limit-per-10m:12}") int maxRequestsPerWindow) {
        this.maxRequestsPerWindow = maxRequestsPerWindow;
    }

    public void checkAllowed(String key) {
        String safeKey = (key == null || key.isBlank()) ? "anonymous" : key;
        Instant now = Instant.now();
        Instant cutoff = now.minus(WINDOW);

        if (requestsByKey.size() > CLEANUP_THRESHOLD) {
            evictExpiredEntries(cutoff);
        }

        Deque<Instant> timestamps = requestsByKey.computeIfAbsent(safeKey, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequestsPerWindow) {
                throw new RateLimitExceededException(
                        "Przekroczono limit skanowania zdjęć (" + maxRequestsPerWindow + " / 10 min). Spróbuj za chwilę."
                );
            }
            timestamps.addLast(now);
        }
    }

    private void evictExpiredEntries(Instant cutoff) {
        requestsByKey.entrySet().removeIf(entry -> {
            Deque<Instant> deque = entry.getValue();
            synchronized (deque) {
                while (!deque.isEmpty() && deque.peekFirst().isBefore(cutoff)) {
                    deque.pollFirst();
                }
                return deque.isEmpty();
            }
        });
    }
}
