package com.example.Backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "monitoring")
public class MonitoringProperties {

    private String transport = "ssh";
    private long pollIntervalMs = 10000;
    private final Poll poll = new Poll();
    private final Health health = new Health();
    private final Circuit circuit = new Circuit();
    private final Discovery discovery = new Discovery();
    private final Ws ws = new Ws();
    private final Dev dev = new Dev();

    public String getTransport() { return transport; }
    public void setTransport(String transport) { this.transport = transport; }

    public long getPollIntervalMs() { return pollIntervalMs; }
    public void setPollIntervalMs(long pollIntervalMs) { this.pollIntervalMs = pollIntervalMs; }

    public Poll getPoll() { return poll; }
    public Health getHealth() { return health; }
    public Circuit getCircuit() { return circuit; }
    public Discovery getDiscovery() { return discovery; }
    public Ws getWs() { return ws; }
    public Dev getDev() { return dev; }

    public static class Poll {
        private int poolSize = 8;

        public int getPoolSize() { return poolSize; }
        public void setPoolSize(int poolSize) { this.poolSize = poolSize; }
    }

    public static class Health {
        private int staleAfterSec = 25;
        private int offlineAfterSec = 90;

        public int getStaleAfterSec() { return staleAfterSec; }
        public void setStaleAfterSec(int staleAfterSec) { this.staleAfterSec = staleAfterSec; }

        public int getOfflineAfterSec() { return offlineAfterSec; }
        public void setOfflineAfterSec(int offlineAfterSec) { this.offlineAfterSec = offlineAfterSec; }
    }

    public static class Circuit {
        private int failureThreshold = 3;
        private int openDurationSec = 300;

        public int getFailureThreshold() { return failureThreshold; }
        public void setFailureThreshold(int failureThreshold) {
            this.failureThreshold = failureThreshold;
        }

        public int getOpenDurationSec() { return openDurationSec; }
        public void setOpenDurationSec(int openDurationSec) { this.openDurationSec = openDurationSec; }
    }

    public static class Discovery {
        private long intervalMs = 300_000;
        private final Topology topology = new Topology();
        private final Ad ad = new Ad();

        public long getIntervalMs() { return intervalMs; }
        public void setIntervalMs(long intervalMs) { this.intervalMs = intervalMs; }

        public Topology getTopology() { return topology; }
        public Ad getAd() { return ad; }

        public static class Topology {
            private boolean enabled = true;

            public boolean isEnabled() { return enabled; }
            public void setEnabled(boolean enabled) { this.enabled = enabled; }
        }

        public static class Ad {
            private boolean enabled = false;
            private String url = "ldap://lab-dc.lab.local:389";
            private String base = "DC=lab,DC=local";
            private String filter = "(&(objectCategory=computer)(objectClass=computer))";
            private String user = "";
            private String password = "";

            public boolean isEnabled() { return enabled; }
            public void setEnabled(boolean enabled) { this.enabled = enabled; }

            public String getUrl() { return url; }
            public void setUrl(String url) { this.url = url; }

            public String getBase() { return base; }
            public void setBase(String base) { this.base = base; }

            public String getFilter() { return filter; }
            public void setFilter(String filter) { this.filter = filter; }

            public String getUser() { return user; }
            public void setUser(String user) { this.user = user; }

            public String getPassword() { return password; }
            public void setPassword(String password) { this.password = password; }

            public boolean isConfigured() {
                return user != null && !user.isBlank()
                        && password != null && !password.isBlank();
            }
        }
    }

    public static class Ws {
        private long debounceMs = 400;

        public long getDebounceMs() { return debounceMs; }
        public void setDebounceMs(long debounceMs) { this.debounceMs = debounceMs; }
    }

    public static class Dev {
        private boolean labForceOnline = false;

        public boolean isLabForceOnline() { return labForceOnline; }
        public void setLabForceOnline(boolean labForceOnline) { this.labForceOnline = labForceOnline; }
    }
}
