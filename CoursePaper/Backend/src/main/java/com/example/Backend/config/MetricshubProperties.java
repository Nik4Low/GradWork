package com.example.Backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "monitoring.metricshub")
public class MetricshubProperties {

    /** When transport=metricshub, keep backend SSH PowerShell polling (deprecated; default false). */
    private boolean supplementSsh = false;

    private String otlpPath = "/internal/v1/metrics";

    /** @deprecated No effect when supplement-ssh=false */
    @Deprecated
    private int skipSshIfOtlpFreshSec = 20;

    private String configOutputPath = "C:\\ProgramData\\MetricsHub\\config\\metricshub.yaml";
    private String configTemplatePath = "CoursePaper/Backend/config/metricshub-lab.yaml.example";
    private boolean reloadAgentOnChange = true;
    private long reloadMinIntervalMs = 120_000;
    private String reloadScriptPath = "CoursePaper/Backend/scripts/reload-metricshub-config.ps1";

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

    public String getConfigOutputPath() {
        return configOutputPath;
    }

    public void setConfigOutputPath(String configOutputPath) {
        this.configOutputPath = configOutputPath;
    }

    public String getConfigTemplatePath() {
        return configTemplatePath;
    }

    public void setConfigTemplatePath(String configTemplatePath) {
        this.configTemplatePath = configTemplatePath;
    }

    public boolean isReloadAgentOnChange() {
        return reloadAgentOnChange;
    }

    public void setReloadAgentOnChange(boolean reloadAgentOnChange) {
        this.reloadAgentOnChange = reloadAgentOnChange;
    }

    public long getReloadMinIntervalMs() {
        return reloadMinIntervalMs;
    }

    public void setReloadMinIntervalMs(long reloadMinIntervalMs) {
        this.reloadMinIntervalMs = reloadMinIntervalMs;
    }

    public String getReloadScriptPath() {
        return reloadScriptPath;
    }

    public void setReloadScriptPath(String reloadScriptPath) {
        this.reloadScriptPath = reloadScriptPath;
    }
}
