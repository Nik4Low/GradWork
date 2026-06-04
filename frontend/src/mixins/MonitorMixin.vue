<script>
import { Chart } from "chart.js/auto";

export default {
  data() {
    return {
      _chartInstance: null,
      _prevHist: "",
    };
  },

  computed: {
    cpu() {
      const live = this.sMap && this.selectedId && this.sMap[this.selectedId];
      return live ? (live.cpuLoad ?? 0) : (this.sel ? (this.sel.cpuLoad ?? 0) : 0);
    },
    ram() {
      const live = this.sMap && this.selectedId && this.sMap[this.selectedId];
      return live ? (live.memoryLoad ?? 0) : (this.sel ? (this.sel.memoryLoad ?? 0) : 0);
    },
    netIn() {
      const live = this.sMap && this.selectedId && this.sMap[this.selectedId];
      return live ? (live.networkInKbps ?? 0) : (this.sel ? (this.sel.networkInKbps ?? 0) : 0);
    },
    netOut() {
      const live = this.sMap && this.selectedId && this.sMap[this.selectedId];
      return live ? (live.networkOutKbps ?? 0) : (this.sel ? (this.sel.networkOutKbps ?? 0) : 0);
    },
    chartOrdered() {
      const h = this.history || [];
      return Array.isArray(h) ? h.slice().reverse() : [];
    },
    labels() {
      const ordered = this.chartOrdered || [];
      const now = Date.now();
      return ordered.map((d) => {
        if (!d.t) return "";
        const ms = now - new Date(d.t).getTime();
        if (isNaN(ms)) return "";
        const m = Math.round(ms / 60000);
        return m <= 0 ? "сейчас" : m + " мин";
      });
    },
  },

  methods: {
    pollHistory() {
      if (!this.selectedId || !this.token || this.isSelectedGeoNode) return;
      if (this.historyFor !== this.selectedId) {
        this.history = [];
        this.historyFor = this.selectedId;
        this._prevHist = "";
      }
      this.api("/monitor/stations/" + this.selectedId + "/history?minutes=5", { headers: this.hdr() })
        .then((h) => {
          if (!Array.isArray(h) || h.length === 0) return;
          const j = JSON.stringify(h);
          if (j === this._prevHist) return;
          this._prevHist = j;
          this.history = h.map((x) => ({
            i: x.networkInKbps || 0,
            o: x.networkOutKbps || 0,
            t: x.timestamp || "",
          }));
          if (this._chartInstance) this.updateChart();
        })
        .catch(() => {});
    },

    initChart() {
      const c = this.$refs.trafficChart;
      if (!this.token || !c || this._chartInstance) return;
      const ordered = this.chartOrdered;
      this._chartInstance = new Chart(c, {
        type: "line",
        data: {
          labels: this.labels,
          datasets: [
            {
              label: "IN (Mbps)",
              data: ordered.map((d) => d.i / 1000),
              borderColor: "#1B4965",
              backgroundColor: "rgba(27,73,101,0.12)",
              borderWidth: 2,
              tension: 0.3,
              fill: "origin",
              pointRadius: 0,
            },
            {
              label: "OUT (Mbps)",
              data: ordered.map((d) => d.o / 1000),
              borderColor: "#C8102E",
              backgroundColor: "rgba(200,16,46,0.12)",
              borderWidth: 2,
              tension: 0.3,
              fill: "origin",
              pointRadius: 0,
            },
          ],
        },
        options: {
          responsive: true,
          maintainAspectRatio: false,
          animation: false,
          events: ["mousemove", "mouseout", "click", "touchstart", "touchmove"],
          scales: {
            x: { title: { display: true, text: "Время (последние 5 мин)" }, grid: { display: false } },
            y: {
              beginAtZero: true,
              title: { display: true, text: "Mbps" },
              grid: { color: "rgba(119,141,169,0.2)" },
            },
          },
          plugins: { legend: { position: "bottom" } },
        },
      });
      this.chartOk = true;
    },

    updateChart() {
      if (!this._chartInstance) return;
      const ordered = this.chartOrdered;
      this._chartInstance.data.labels = this.labels;
      this._chartInstance.data.datasets[0].data = ordered.map((d) => d.i / 1000);
      this._chartInstance.data.datasets[1].data = ordered.map((d) => d.o / 1000);
      this._chartInstance.update("none");
    },

    killChart() {
      if (this._chartInstance) {
        this._chartInstance.destroy();
        this._chartInstance = null;
      }
      this.chartOk = false;
    },

    badge(st) {
      const v = (st || "").toLowerCase();
      if (v === "online") return "status-online";
      if (v === "stale" || v === "warning") return "status-warning";
      return "status-offline";
    },

    gColor(p) {
      return p > 80 ? "gauge-fill--high" : p > 60 ? "gauge-fill--mid" : "gauge-fill--normal";
    },

    mbps(k) {
      return ((k || 0) / 1000).toFixed(2);
    },

    scrollLogsToBottom() {
      const el = this.$refs.logScroll;
      if (el) el.scrollTop = el.scrollHeight;
    },
  },

  watch: {
    selectedNodeIds(ids) {
      const id = ids && ids.length > 0 ? ids[0] : null;
      if (id === this.selectedId) return;
      this.selectedId = id;
      this.history = [];
      this.historyFor = null;
      this._prevHist = "";
      this.killChart();
    },
    tab() { this.killChart(); },
    collapsed() { this.killChart(); },
  },
};
</script>

<template><span style="display:none" aria-hidden="true" /></template>
