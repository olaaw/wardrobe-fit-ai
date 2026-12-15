package com.olaaw.wardrobefit.api;

/**
 * Resolves the anonymous visitor identifier from the X-Wardrobe-Visitor header,
 * falling back to "default" when omitted for local/CLI compatibility.
 */
public final class VisitorContext {

    public static final String HEADER_NAME = "X-Wardrobe-Visitor";
    public static final String DEFAULT_VISITOR = "default";
    private static final int MAX_LENGTH = 64;

    private VisitorContext() {
    }

    public static String resolveVisitorId(String rawHeader) {
        if (rawHeader == null || rawHeader.isBlank()) {
            return DEFAULT_VISITOR;
        }
        String trimmed = rawHeader.trim();
        return trimmed.length() > MAX_LENGTH ? trimmed.substring(0, MAX_LENGTH) : trimmed;
    }
}
