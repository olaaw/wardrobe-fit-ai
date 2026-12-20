package com.olaaw.wardrobefit.api;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Checks whether personal PIN mode is enabled and verifies the user's PIN,
 * with basic brute-force rate limiting per client IP.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Duration WINDOW = Duration.ofMinutes(10);
    private static final int CLEANUP_THRESHOLD = 256;

    private final PrivateAccessFilter accessFilter;
    private final int maxFailedAttemptsPer10m;
    private final ConcurrentHashMap<String, Deque<Instant>> failedAttemptsByIp = new ConcurrentHashMap<>();

    public AuthController(
            PrivateAccessFilter accessFilter,
            @Value("${wardrobe.security.pin-max-failed-attempts-per-10m:10}") int maxFailedAttemptsPer10m
    ) {
        this.accessFilter = accessFilter;
        this.maxFailedAttemptsPer10m = maxFailedAttemptsPer10m;
    }

    @GetMapping("/status")
    public AuthStatusResponse status(
            @RequestHeader(value = PrivateAccessFilter.PIN_HEADER, required = false) String providedPin
    ) {
        boolean pinRequired = accessFilter.isPinEnabled();
        boolean authenticated = !pinRequired || accessFilter.isValidPin(providedPin);
        return new AuthStatusResponse(pinRequired, authenticated, accessFilter.hasOwnerVisitorId());
    }

    @PostMapping("/verify")
    public ResponseEntity<AuthStatusResponse> verify(
            @RequestBody(required = false) VerifyPinRequest request,
            HttpServletRequest servletRequest
    ) {
        String ipKey = resolveClientIp(servletRequest);
        checkNotLockedOut(ipKey);

        String pin = request == null ? null : request.pin();
        boolean pinRequired = accessFilter.isPinEnabled();
        boolean valid = !pinRequired || accessFilter.isValidPin(pin);
        AuthStatusResponse body = new AuthStatusResponse(pinRequired, valid, accessFilter.hasOwnerVisitorId());
        if (!valid) {
            recordFailedAttempt(ipKey);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
        }
        failedAttemptsByIp.remove(ipKey);
        return ResponseEntity.ok(body);
    }

    private void checkNotLockedOut(String ipKey) {
        Deque<Instant> attempts = failedAttemptsByIp.get(ipKey);
        if (attempts == null) {
            return;
        }
        Instant cutoff = Instant.now().minus(WINDOW);
        synchronized (attempts) {
            while (!attempts.isEmpty() && attempts.peekFirst().isBefore(cutoff)) {
                attempts.pollFirst();
            }
            if (attempts.size() >= maxFailedAttemptsPer10m) {
                throw new RateLimitExceededException(
                        "Zbyt wiele nieudanych prób wpisania PIN-u. Spróbuj ponownie za kilka minut."
                );
            }
        }
    }

    private void recordFailedAttempt(String ipKey) {
        Instant now = Instant.now();
        Instant cutoff = now.minus(WINDOW);
        if (failedAttemptsByIp.size() > CLEANUP_THRESHOLD) {
            failedAttemptsByIp.entrySet().removeIf(entry -> {
                Deque<Instant> deque = entry.getValue();
                synchronized (deque) {
                    while (!deque.isEmpty() && deque.peekFirst().isBefore(cutoff)) {
                        deque.pollFirst();
                    }
                    return deque.isEmpty();
                }
            });
        }
        Deque<Instant> attempts = failedAttemptsByIp.computeIfAbsent(ipKey, k -> new ArrayDeque<>());
        synchronized (attempts) {
            while (!attempts.isEmpty() && attempts.peekFirst().isBefore(cutoff)) {
                attempts.pollFirst();
            }
            attempts.addLast(now);
        }
    }

    private static String resolveClientIp(HttpServletRequest request) {
        String ip = request == null ? null : request.getRemoteAddr();
        return (ip == null || ip.isBlank()) ? "unknown" : ip;
    }

    public record VerifyPinRequest(String pin) {
    }

    public record AuthStatusResponse(boolean pinRequired, boolean authenticated, boolean unifiedWardrobe) {
    }
}
