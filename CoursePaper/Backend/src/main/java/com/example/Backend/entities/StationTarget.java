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

    /** Hostname or IP used for WinRM / Test-Connection. */
    public String connectionHost() {
        if (ipOverride != null && !ipOverride.isBlank()) {
            return ipOverride.trim();
        }
        return hostname;
    }
}
