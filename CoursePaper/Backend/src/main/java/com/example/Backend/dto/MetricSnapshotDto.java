package com.example.Backend.dto;

import com.example.Backend.entities.MetricSnapshot;

public class MetricSnapshotDto {
    private String timestamp;
    private Double cpuPercent;
    private Double ramUsedPercent;
    private Double networkInKbps;
    private Double networkOutKbps;

    public static MetricSnapshotDto from(MetricSnapshot s) {
        MetricSnapshotDto dto = new MetricSnapshotDto();
        dto.timestamp = s.getTimestamp().toString();
        dto.cpuPercent = s.getCpuPercent();
        dto.ramUsedPercent = s.getRamUsedPercent();
        if (s.getNetworkInBytesPerSec() != null)
            dto.networkInKbps = s.getNetworkInBytesPerSec() * 8.0 / 1000.0;
        if (s.getNetworkOutBytesPerSec() != null)
            dto.networkOutKbps = s.getNetworkOutBytesPerSec() * 8.0 / 1000.0;
        return dto;
    }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public Double getCpuPercent() { return cpuPercent; }
    public void setCpuPercent(Double cpuPercent) { this.cpuPercent = cpuPercent; }

    public Double getRamUsedPercent() { return ramUsedPercent; }
    public void setRamUsedPercent(Double ramUsedPercent) { this.ramUsedPercent = ramUsedPercent; }

    public Double getNetworkInKbps() { return networkInKbps; }
    public void setNetworkInKbps(Double networkInKbps) { this.networkInKbps = networkInKbps; }

    public Double getNetworkOutKbps() { return networkOutKbps; }
    public void setNetworkOutKbps(Double networkOutKbps) { this.networkOutKbps = networkOutKbps; }
}
