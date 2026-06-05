package com.example.Backend.services.discovery;

import java.util.Locale;

public final class DiscoveryIdSanitizer {

    private DiscoveryIdSanitizer() {}

    public static String sanitizeId(String raw) {
        if (raw == null) {
            return "unknown";
        }
        String s = raw.trim().toLowerCase(Locale.ROOT);
        int dot = s.indexOf('.');
        if (dot > 0) {
            s = s.substring(0, dot);
        }
        return s.replaceAll("[^a-z0-9_-]", "-");
    }
}
