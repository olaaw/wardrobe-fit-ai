package com.olaaw.wardrobefit.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Checks whether personal PIN mode is enabled and verifies the user's PIN.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final PrivateAccessFilter accessFilter;

    public AuthController(PrivateAccessFilter accessFilter) {
        this.accessFilter = accessFilter;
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
    public ResponseEntity<AuthStatusResponse> verify(@RequestBody(required = false) VerifyPinRequest request) {
        String pin = request == null ? null : request.pin();
        boolean pinRequired = accessFilter.isPinEnabled();
        boolean valid = !pinRequired || accessFilter.isValidPin(pin);
        AuthStatusResponse body = new AuthStatusResponse(pinRequired, valid, accessFilter.hasOwnerVisitorId());
        if (!valid) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
        }
        return ResponseEntity.ok(body);
    }

    public record VerifyPinRequest(String pin) {
    }

    public record AuthStatusResponse(boolean pinRequired, boolean authenticated, boolean unifiedWardrobe) {
    }
}
