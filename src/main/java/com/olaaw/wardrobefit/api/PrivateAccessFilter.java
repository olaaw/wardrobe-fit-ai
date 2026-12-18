package com.olaaw.wardrobefit.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Optional personal-mode gate. When {@code wardrobe.security.access-pin} is configured
 * (e.g. via {@code APP_ACCESS_PIN}), all API and docs endpoints except {@code /api/health}
 * and {@code /api/auth/**} require a matching {@code X-Wardrobe-Pin} header.
 *
 * When {@code wardrobe.security.owner-visitor-id} is also configured, all authenticated
 * requests are unified under that single visitor ID so phone and desktop share one wardrobe.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class PrivateAccessFilter extends OncePerRequestFilter {

    public static final String PIN_HEADER = "X-Wardrobe-Pin";

    private final String accessPin;
    private final String ownerVisitorId;

    public PrivateAccessFilter(
            @Value("${wardrobe.security.access-pin:}") String accessPin,
            @Value("${wardrobe.security.owner-visitor-id:}") String ownerVisitorId
    ) {
        this.accessPin = accessPin == null ? "" : accessPin.trim();
        this.ownerVisitorId = ownerVisitorId == null ? "" : ownerVisitorId.trim();
    }

    public boolean isPinEnabled() {
        return !accessPin.isEmpty();
    }

    public boolean isValidPin(String candidate) {
        if (!isPinEnabled()) {
            return true;
        }
        if (candidate == null || candidate.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                accessPin.getBytes(StandardCharsets.UTF_8),
                candidate.trim().getBytes(StandardCharsets.UTF_8)
        );
    }

    public boolean hasOwnerVisitorId() {
        return !ownerVisitorId.isEmpty();
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();

        if (!isPinEnabled()) {
            filterChain.doFilter(wrapWithOwnerVisitorIfConfigured(request), response);
            return;
        }

        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || isPublicPath(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String providedPin = request.getHeader(PIN_HEADER);
        if (!isValidPin(providedPin)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"error\":\"Wymagany kod dostępu (PIN)\"}");
            return;
        }

        filterChain.doFilter(wrapWithOwnerVisitorIfConfigured(request), response);
    }

    private boolean isPublicPath(String path) {
        if (path == null) {
            return true;
        }
        if (path.equals("/api/health") || path.startsWith("/api/auth/")) {
            return true;
        }
        boolean isProtected = path.startsWith("/api/")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs");
        return !isProtected;
    }

    private HttpServletRequest wrapWithOwnerVisitorIfConfigured(HttpServletRequest request) {
        if (!hasOwnerVisitorId()) {
            return request;
        }
        return new OwnerVisitorRequestWrapper(request, ownerVisitorId);
    }

    private static final class OwnerVisitorRequestWrapper extends HttpServletRequestWrapper {
        private final String ownerVisitorId;

        private OwnerVisitorRequestWrapper(HttpServletRequest request, String ownerVisitorId) {
            super(request);
            this.ownerVisitorId = ownerVisitorId;
        }

        @Override
        public String getHeader(String name) {
            if (VisitorContext.HEADER_NAME.equalsIgnoreCase(name)) {
                return ownerVisitorId;
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (VisitorContext.HEADER_NAME.equalsIgnoreCase(name)) {
                return Collections.enumeration(List.of(ownerVisitorId));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new LinkedHashSet<>();
            Enumeration<String> existing = super.getHeaderNames();
            if (existing != null) {
                while (existing.hasMoreElements()) {
                    names.add(existing.nextElement());
                }
            }
            names.add(VisitorContext.HEADER_NAME);
            return Collections.enumeration(names);
        }
    }
}
