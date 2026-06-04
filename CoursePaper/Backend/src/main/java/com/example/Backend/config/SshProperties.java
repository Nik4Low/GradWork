package com.example.Backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "monitoring.ssh")
public class SshProperties {

    private String user = "";
    private String password = "";
    private String privateKeyPath = "";
    private int port = 22;
    /** @deprecated use {@link #getCommandTimeoutSec()} */
    private int timeoutSec = 15;
    private int connectTimeoutSec = 5;
    private int commandTimeoutSec = 15;
    private boolean strictHostKeyChecking = false;
    private boolean markOfflineOnFailure = true;
    /** Comma-separated station_targets ids to skip (empty = poll all enabled targets). */
    private String skipTargetIds = "";

    public String getUser() { return user; }
    public void setUser(String user) { this.user = user; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getPrivateKeyPath() { return privateKeyPath; }
    public void setPrivateKeyPath(String privateKeyPath) { this.privateKeyPath = privateKeyPath; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    public int getTimeoutSec() { return timeoutSec; }
    public void setTimeoutSec(int timeoutSec) {
        this.timeoutSec = timeoutSec;
        if (this.commandTimeoutSec == 15 || this.commandTimeoutSec == 0) {
            this.commandTimeoutSec = timeoutSec;
        }
    }

    public int getConnectTimeoutSec() { return connectTimeoutSec; }
    public void setConnectTimeoutSec(int connectTimeoutSec) { this.connectTimeoutSec = connectTimeoutSec; }

    public int getCommandTimeoutSec() {
        return commandTimeoutSec > 0 ? commandTimeoutSec : timeoutSec;
    }

    public void setCommandTimeoutSec(int commandTimeoutSec) { this.commandTimeoutSec = commandTimeoutSec; }

    public boolean isStrictHostKeyChecking() { return strictHostKeyChecking; }
    public void setStrictHostKeyChecking(boolean strictHostKeyChecking) {
        this.strictHostKeyChecking = strictHostKeyChecking;
    }

    public boolean isMarkOfflineOnFailure() { return markOfflineOnFailure; }
    public void setMarkOfflineOnFailure(boolean markOfflineOnFailure) {
        this.markOfflineOnFailure = markOfflineOnFailure;
    }

    public String getSkipTargetIds() { return skipTargetIds; }
    public void setSkipTargetIds(String skipTargetIds) { this.skipTargetIds = skipTargetIds; }

    public boolean isSkippedTarget(String targetId) {
        if (skipTargetIds == null || skipTargetIds.isBlank() || targetId == null) {
            return false;
        }
        for (String part : skipTargetIds.split(",")) {
            if (targetId.equalsIgnoreCase(part.trim())) {
                return true;
            }
        }
        return false;
    }

    public boolean isConfigured() {
        if (user == null || user.isBlank()) {
            return false;
        }
        boolean hasPassword = password != null && !password.isBlank();
        boolean hasKey = privateKeyPath != null && !privateKeyPath.isBlank();
        return hasPassword || hasKey;
    }
}
