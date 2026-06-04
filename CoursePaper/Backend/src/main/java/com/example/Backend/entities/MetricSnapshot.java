package com.example.Backend.entities;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "metric_snapshots", indexes = {
    @Index(name = "idx_ms_hostname_ts", columnList = "hostname, timestamp DESC")
})
public class MetricSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String hostname;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    private Double cpuPercent;
    private Double ramTotalGb;
    private Double ramUsedGb;
    private Double ramUsedPercent;
    private Long networkInBytesPerSec;
    private Long networkOutBytesPerSec;

    @Column(columnDefinition = "TEXT")
    private String diskUsageJson;

    private String ipAddress;
    private String macAddress;
    private String operatingSystem;
    private String domain;
    private String status;

    public MetricSnapshot() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getHostname() { return hostname; }
    public void setHostname(String hostname) { this.hostname = hostname; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public Double getCpuPercent() { return cpuPercent; }
    public void setCpuPercent(Double cpuPercent) { this.cpuPercent = cpuPercent; }

    public Double getRamTotalGb() { return ramTotalGb; }
    public void setRamTotalGb(Double ramTotalGb) { this.ramTotalGb = ramTotalGb; }

    public Double getRamUsedGb() { return ramUsedGb; }
    public void setRamUsedGb(Double ramUsedGb) { this.ramUsedGb = ramUsedGb; }

    public Double getRamUsedPercent() { return ramUsedPercent; }
    public void setRamUsedPercent(Double ramUsedPercent) { this.ramUsedPercent = ramUsedPercent; }

    public Long getNetworkInBytesPerSec() { return networkInBytesPerSec; }
    public void setNetworkInBytesPerSec(Long networkInBytesPerSec) { this.networkInBytesPerSec = networkInBytesPerSec; }

    public Long getNetworkOutBytesPerSec() { return networkOutBytesPerSec; }
    public void setNetworkOutBytesPerSec(Long networkOutBytesPerSec) { this.networkOutBytesPerSec = networkOutBytesPerSec; }

    public String getDiskUsageJson() { return diskUsageJson; }
    public void setDiskUsageJson(String diskUsageJson) { this.diskUsageJson = diskUsageJson; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getMacAddress() { return macAddress; }
    public void setMacAddress(String macAddress) { this.macAddress = macAddress; }

    public String getOperatingSystem() { return operatingSystem; }
    public void setOperatingSystem(String operatingSystem) { this.operatingSystem = operatingSystem; }

    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
