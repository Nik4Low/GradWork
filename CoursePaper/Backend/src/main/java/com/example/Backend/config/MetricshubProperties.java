package com.example.Backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "monitoring.metricshub")
public class MetricshubProperties {

    /** When transport=metricshub, keep SSH PowerShell polling until remote Windows OTLP metrics are stable. */
    private boolean supplementSsh = true;

    private String otlpPath = "/internal/v1/metrics";

    /** Skip SSH poll when OTLP updated target within this many seconds. */
    private int skipSshIfOtlpFreshSec = 20;

    public boolean isSupplementSsh() {
        return supplementSsh;
    }

    public void setSupplementSsh(boolean supplementSsh) {
        this.supplementSsh = supplementSsh;
    }

    public String getOtlpPath() {
        return otlpPath;
    }

    public void setOtlpPath(String otlpPath) {
        this.otlpPath = otlpPath;
    }

    public int getSkipSshIfOtlpFreshSec() {
        return skipSshIfOtlpFreshSec;
    }

    public void setSkipSshIfOtlpFreshSec(int skipSshIfOtlpFreshSec) {
        this.skipSshIfOtlpFreshSec = skipSshIfOtlpFreshSec;
    }
}
