<script>
const API_BASE = import.meta.env.VITE_API_BASE || "/api";
const ROOT_LEVEL_ID = import.meta.env.VITE_ROOT_LEVEL_ID || "region:kam";
const BOOKMARKS_KEY = import.meta.env.VITE_BOOKMARKS_KEY || "mchs_nav_bookmarks";
const LAYOUT_CACHE_KEY = import.meta.env.VITE_LAYOUT_CACHE_KEY || "mchs_node_layouts_v1";
const LAST_VIEW_KEY = import.meta.env.VITE_LAST_VIEW_KEY || "mchs_last_view_v1";
const STATION_POLL = 15000;
const TOPO_POLL = 60000;
const HISTORY_POLL = 30000;
const LOG_POLL = 15000;

export default {
  computed: {
    healthSummary() {
      const s = this.stations || [];
      let online = 0;
      for (let i = 0; i < s.length; i++) {
        const st = (s[i].status || "").toLowerCase();
        if (st === "online" || st === "stale") online++;
      }
      return { total: s.length, online, offline: s.length - online };
    },
  },
  methods: {
    hdr() {
      const h = { "Content-Type": "application/json" };
      if (this.token) h.Authorization = "Bearer " + this.token;
      return h;
    },

    api(p, o) {
      o = o || {};
      return fetch(API_BASE + p, o).then((r) => {
        // Spring Security: неавторизованный доступ к /api/* часто даёт 403, /auth/me — 401
        if (r.status === 401 || (r.status === 403 && this.token)) {
          this.token = "";
          localStorage.removeItem("authToken");
          this.disconnectWebSocket && this.disconnectWebSocket();
          return Promise.reject(new Error("auth"));
        }
        if (!r.ok) return r.text().then((t) => Promise.reject(new Error(t)));
        if (r.status === 204) return null;
        return r.json();
      });
    },

    login() {
      if (!this.loginUser || !this.loginPass) {
        this.loginErr = "Введите логин и пароль";
        return;
      }
      this.loading = true;
      this.loginErr = "";
      this.api("/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username: this.loginUser, password: this.loginPass }),
      })
        .then((r) => {
          this.token = r.token;
          this.profile = { username: r.username, displayName: r.displayName, role: r.role };
          localStorage.setItem("authToken", this.token);
          return this.boot();
        })
        .catch((e) => {
          if ((e && e.message) === "auth") {
            this.loginErr = "Сессия истекла. Войдите снова.";
          } else if (this.token) {
            this.navError = "Вход OK, но загрузка данных не удалась: " + (e.message || "");
          } else {
            this.loginErr = "Неверный логин или пароль";
          }
        })
        .finally(() => { this.loading = false; });
    },

    logout() {
      this.disconnectWebSocket();
      this.stopPollingFallback();
      this.resetNavState();
      this.token = "";
      this.profile = null;
      this.stations = [];
      this.sMap = {};
      localStorage.removeItem("authToken");
    },

    boot() {
      if (!this.token) return Promise.resolve();
      this.loadBookmarks();
      if (this.loadLayoutCacheFromStorage) this.loadLayoutCacheFromStorage();
      return this.api("/auth/me", { headers: this.hdr() })
        .then((profile) => {
          this.profile = profile;
          return this.api("/monitor/stations", { headers: this.hdr() });
        })
        .then((stations) => {
          this.setStations(stations);
          if (this.restoreLastViewNavigation) {
            return this.restoreLastViewNavigation();
          }
          return this.goToLevel(ROOT_LEVEL_ID);
        })
        .then(() => {
          this.pollHistory();
          this.pollLogs();
          return this.initRealtime();
        })
        .catch((e) => {
          this.navError = "Ошибка загрузки: " + (e.message || "см. консоль браузера F12");
          throw e;
        });
    },

    setStations(arr) {
      if (!Array.isArray(arr)) return;
      if (!arr.length) return;

      this.stations = arr;
      const m = Object.assign({}, this.sMap || {});
      for (let i = 0; i < arr.length; i++) {
        const st = arr[i];
        if (st && st.id) {
          m[st.id] = Object.assign({}, m[st.id] || {}, st);
        }
      }
      this.sMap = m;
      this.edgeTick++;
      if (this.mergeStationMetricsIntoViewNodes) this.mergeStationMetricsIntoViewNodes();
      if (this.syncSelectionToView) this.syncSelectionToView();
    },

    applyStationPatch(st) {
      if (!st || !st.id) return;
      const m = Object.assign({}, this.sMap || {});
      m[st.id] = Object.assign({}, m[st.id] || {}, st);
      this.sMap = m;
      const list = (this.stations || []).slice();
      let found = false;
      for (let i = 0; i < list.length; i++) {
        if (list[i].id === st.id) {
          list[i] = Object.assign({}, list[i], st);
          found = true;
          break;
        }
      }
      if (!found) list.push(st);
      this.stations = list;
      this.edgeTick++;
      if (this.mergeStationMetricsIntoViewNodes) this.mergeStationMetricsIntoViewNodes();
      if (this.syncSelectionToView) this.syncSelectionToView();
    },

    mergeStationMetricsIntoViewNodes() {
      const nodes = this.viewNodes;
      const sm = this.sMap || {};
      if (!nodes || !Object.keys(nodes).length) return;

      let changed = false;
      const next = Object.assign({}, nodes);
      Object.keys(next).forEach((id) => {
        const st = sm[id];
        const n = next[id];
        if (!st || !n) return;
        const role = (n.nodeRole || "").toUpperCase();
        if (role !== "DEVICE" && !n.deviceType) return;
        const patch = {
          status: st.status,
          cpuLoad: st.cpuLoad,
          memoryLoad: st.memoryLoad,
          networkInKbps: st.networkInKbps,
          networkOutKbps: st.networkOutKbps,
          ipAddress: st.ipAddress != null ? st.ipAddress : n.ipAddress,
        };
        const differs =
          n.status !== patch.status
          || n.cpuLoad !== patch.cpuLoad
          || n.memoryLoad !== patch.memoryLoad
          || n.networkInKbps !== patch.networkInKbps
          || n.networkOutKbps !== patch.networkOutKbps;
        if (differs) {
          next[id] = Object.assign({}, n, patch);
          changed = true;
        }
      });
      if (changed) this.viewNodes = next;
    },

    pollTopo() {
      // Stations refresh via /topic/stations; level layout reload would reset dragged positions.
    },

    pollStations() {
      if (!this.token || this.saving) return;
      this.api("/monitor/stations", { headers: this.hdr() })
        .then((s) => this.setStations(s))
        .catch(() => {});
    },
  },
};

export { API_BASE, ROOT_LEVEL_ID, BOOKMARKS_KEY, LAYOUT_CACHE_KEY, LAST_VIEW_KEY, STATION_POLL, TOPO_POLL, HISTORY_POLL, LOG_POLL };
</script>

<template><span style="display:none" aria-hidden="true" /></template>
