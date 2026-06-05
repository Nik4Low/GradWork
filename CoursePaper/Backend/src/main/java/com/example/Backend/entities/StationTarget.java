package com.example.Backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "station_targets")
public class StationTarget {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "hostname", nullable = false)
    private String hostname;

    @Column(name = "ip_override")
    private String ipOverride;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "last_seen_at")
    private LocalDateTime lastSeenAt;

    @Column(name = "last_error", length = 1024)
    private String lastError;

    @Column(name = "discovery_source", length = 32)
    private String discoverySource;

    @Column(name = "last_discovered_at")
    private LocalDateTime lastDiscoveredAt;

    @Column(name = "missing_discovery_cycles", nullable = false)
    private int missingDiscoveryCycles = 0;

    public StationTarget() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getHostname() { return hostname; }
    public void setHostname(String hostname) { this.hostname = hostname; }

    public String getIpOverride() { return ipOverride; }
    public void setIpOverride(String ipOverride) { this.ipOverride = ipOverride; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public LocalDateTime getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(LocalDateTime lastSeenAt) { this.lastSeenAt = lastSeenAt; }

    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }

    public String getDiscoverySource() { return discoverySource; }
    public void setDiscoverySource(String discoverySource) { this.discoverySource = discoverySource; }

    public LocalDateTime getLastDiscoveredAt() { return lastDiscoveredAt; }
    public void setLastDiscoveredAt(LocalDateTime lastDiscoveredAt) { this.lastDiscoveredAt = lastDiscoveredAt; }

    public int getMissingDiscoveryCycles() { return missingDiscoveryCycles; }
    public void setMissingDiscoveryCycles(int missingDiscoveryCycles) {
        this.missingDiscoveryCycles = missingDiscoveryCycles;
    }

    /** Hostname or IP used for SSH polling and connectivity checks. */
    public String connectionHost() {
        if (ipOverride != null && !ipOverride.isBlank()) {
            return ipOverride.trim();
        }
        return hostname;
    }
}
