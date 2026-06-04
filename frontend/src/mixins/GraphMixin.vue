<script>
export default {
  computed: {
    gNodes() {
      const nodes = this.viewNodes || {};
      const out = {};
      Object.keys(nodes).forEach((id) => {
        out[id] = Object.assign({ id }, nodes[id]);
      });
      return out;
    },

    gEdges() {
      void this.edgeTick;
      const raw = this.viewEdges || {};
      const out = {};
      Object.keys(raw).forEach((id) => {
        const e = raw[id];
        const tgt = this.sMap[e.target];
        const src = this.sMap[e.source];
        const ws = (tgt && (tgt.deviceType || "").toLowerCase() === "workstation") ? tgt
          : (src && (src.deviceType || "").toLowerCase() === "workstation") ? src
          : (tgt || src);
        const wsStatus = ws ? (ws.status || "").toLowerCase() : "";
        const online = wsStatus === "online" || wsStatus === "stale";
        let linkSt = "offline";
        if (online) {
          linkSt = ((ws.networkInKbps || 0) + (ws.networkOutKbps || 0)) > 0 ? "traffic" : "idle";
        }
        out[id] = Object.assign({}, e, { _st: linkSt, label: linkSt === "offline" ? "Нет связи" : "" });
      });
      return out;
    },

    gLayouts() {
      return { nodes: this.viewLayouts || {} };
    },

    sel() {
      if (!this.selectedId) return null;
      if (this.isSelectedGeoNode) return this.selectedViewNode;
      const live = this.sMap && this.sMap[this.selectedId];
      if (live) return live;
      return this.selectedViewNode || null;
    },

    isOffline() {
      if (this.isSelectedGeoNode) return false;
      const live = this.sMap && this.selectedId && this.sMap[this.selectedId];
      if (live) return (live.status || "").toLowerCase() !== "online";
      const vn = this.selectedViewNode;
      if (vn && (vn.nodeRole || "").toUpperCase() === "DEVICE") {
        return (vn.status || "").toLowerCase() !== "online";
      }
      return true;
    },

    /** Слот плана этажа должен быть в слое base внутри viewport (не #background). */
    graphLayers() {
      if (this.viewMode === "floor" && this.backgroundUrl) {
        return { "floor-plan": "base" };
      }
      return {};
    },

    cfg() {
      const sm = this.sMap;
      const vn = this.viewNodes || {};
      void this.edgeTick;
      void this.stations;
      const floorMode = this.viewMode === "floor";
      return {
        view: {
          // Viewport restored manually (see restoreGraphViewOrFit) — avoids drift after F5 / layer switch.
          autoPanAndZoomOnLoad: false,
          fitContentMargin: floorMode ? "8%" : "10%",
          panEnabled: floorMode,
          zoomEnabled: true,
          mouseWheelZoomEnabled: true,
          doubleClickZoomEnabled: floorMode,
          scalingObjects: floorMode,
          minZoomLevel: floorMode ? 0.12 : 0.25,
          maxZoomLevel: floorMode ? 4 : 2,
        },
        node: {
          selectable: true,
          draggable: (n) => {
            const src = vn[n.id] || {};
            if (src.draggable === false) return false;
            const role = (src.nodeRole || "").toUpperCase();
            if (role === "ROOM") return false;
            if (role === "DEVICE") return floorMode;
            if (role === "NAV") return this.viewMode === "level";
            if (src.draggable === true) return true;
            return role === "GENERIC";
          },
          normal: {
            radius: (n) => {
              const src = vn[n.id] || {};
              const role = (src.nodeRole || "").toUpperCase();
              if (role === "NAV") return src.size || 6;
              if (floorMode && (role === "DEVICE" || role === "ROOM")) return 1;
              return src.size || 12;
            },
            color: (n) => {
              const src = vn[n.id] || {};
              if (src.color) return src.color;
              const s = sm[n.id];
              if (!s) return "#E85D04";
              return (s.status || "").toLowerCase() === "online" ? "#1B4965" : "#C8102E";
            },
            strokeWidth: (n) => {
              const src = vn[n.id] || {};
              return (src.nodeRole || "").toUpperCase() === "NAV" ? 1.5 : 3;
            },
            strokeColor: (n) => {
              const src = vn[n.id] || {};
              if ((src.nodeRole || "").toUpperCase() === "NAV") return "#003049";
              const s = sm[n.id];
              if (!s) return "#778DA9";
              return (s.status || "").toLowerCase() === "online" ? "#003049" : "#C8102E";
            },
          },
          hover: { color: "#FF8C42" },
          label: {
            visible: (n) => {
              const src = vn[n.id] || {};
              const role = (src.nodeRole || "").toUpperCase();
              if (floorMode && (role === "DEVICE" || role === "ROOM")) return false;
              if (role === "NAV") return !!(src.name || n.name);
              if (src.hideIcon) return false;
              return true;
            },
            fontSize: (n) => {
              const src = vn[n.id] || {};
              if ((src.nodeRole || "").toUpperCase() === "NAV") {
                return src.fontSize || 11;
              }
              return 12;
            },
            color: "#1B263B",
            direction: (n) => {
              const src = vn[n.id] || {};
              return src.labelDirection || "south";
            },
            position: (n) => {
              const src = vn[n.id] || {};
              return src.labelPosition || "outside";
            },
          },
        },
        edge: {
          selectable: false,
          normal: {
            width: 2.5,
            color: (e) => (e._st === "offline" ? "#C8102E" : "#5FA8D3"),
            dasharray: (e) => (e._st === "offline" ? "5 3" : "8 4"),
            linecap: (e) => (e._st === "traffic" ? "round" : "butt"),
            animate: (e) => e._st === "traffic",
            animationSpeed: 50,
          },
          hover: { width: 4 },
          label: { fontSize: 10, color: "#415A77" },
        },
      };
    },
  },

  methods: {
    onGraphNodeClick(nodeId) {
      this.selectedId = nodeId;
      this.selectedNodeIds = [nodeId];
      const n = (this.viewNodes || {})[nodeId];
      const role = (n && n.nodeRole || "").toUpperCase();
      if (role === "NAV") {
        this.tab = "monitor";
        return;
      }
      if (n && n.deviceType && this.sMap[nodeId]) {
        this.tab = "monitor";
      }
    },
  },
};
</script>

<template><span style="display:none" aria-hidden="true" /></template>
