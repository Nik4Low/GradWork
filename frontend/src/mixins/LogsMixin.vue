<script>
const _lastLogState = {};

export default {
  methods: {
    pollLogs() {
      if (!this.token) return;
      this.api("/monitor/stations", { headers: this.hdr() })
        .then((stations) => {
          const now = new Date();
          const ts = "[" + String(now.getDate()).padStart(2, "0") + "." +
            String(now.getMonth() + 1).padStart(2, "0") + " " +
            String(now.getHours()).padStart(2, "0") + ":" +
            String(now.getMinutes()).padStart(2, "0") + ":" +
            String(now.getSeconds()).padStart(2, "0") + "]";

          for (let i = 0; i < stations.length; i++) {
            const s = stations[i];
            const name = (s.stationName || s.name || s.id).toLowerCase();
            const ip = s.ipAddress || "0.0.0.0";
            const status = (s.status || "offline").toLowerCase();
            const inB = Math.round((s.networkInKbps || 0) * 1000 / 8);
            const outB = Math.round((s.networkOutKbps || 0) * 1000 / 8);

            const stateKey = status + "|" + (inB > 0 || outB > 0 ? "traffic" : "idle");
            const prev = _lastLogState[s.id];
            if (prev === stateKey) continue;
            _lastLogState[s.id] = stateKey;

            let line;
            if (status === "stale") {
              line = ts + " " + name + " - " + ip + " stale, metrics outdated";
            } else if (status === "online") {
              if (inB > 0 || outB > 0) {
                line = ts + " " + name + " - " + ip + " data exchange, " + this.fmtBytes(outB) + " sent, " + this.fmtBytes(inB) + " received";
              } else {
                line = ts + " " + name + " - " + ip + " idle, connected";
              }
            } else {
              line = ts + " " + name + " - " + ip + " offline, connection lost";
            }
            this.logs.push(line);
          }
          if (this.logs.length > 500) this.logs = this.logs.slice(-300);
        })
        .catch(() => {});
    },

    fmtBytes(b) {
      if (b < 1024) return b + " bytes";
      if (b < 1048576) return (b / 1024).toFixed(2) + " KB";
      return (b / 1048576).toFixed(2) + " MB";
    },

    clearLogs() {
      this.logs = [];
      Object.keys(_lastLogState).forEach((k) => delete _lastLogState[k]);
    },

    exportLogs() {
      if (!this.logs || this.logs.length === 0) return;
      const text = this.logs.join("\n");
      const blob = new Blob(["\uFEFF" + text], { type: "text/plain;charset=utf-8" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "monitor-logs-" + new Date().toISOString().slice(0, 10) + ".txt";
      a.click();
      URL.revokeObjectURL(url);
    },
  },
};
</script>

<template><span style="display:none" aria-hidden="true" /></template>
