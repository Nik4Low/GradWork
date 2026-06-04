package com.example.Backend.services.discovery;

public record DiscoveredTarget(String id, String hostname, String ipOverride, String source) {
}
