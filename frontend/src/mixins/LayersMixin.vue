<script>
import { ROOT_LEVEL_ID, BOOKMARKS_KEY, LAYOUT_CACHE_KEY, LAST_VIEW_KEY } from "./ApiMixin.vue";
import {
  FLOOR_COORD_SCALE,
  getFloorPlanBounds,
  scaleFloorLayouts,
  unscaleFloorCoord,
} from "../constants/floorPlan.js";

export default {
  computed: {
    navTitle() {
      if (this.viewMode === "floor" && this.floorDetail) return this.floorDetail.name || "";
      if (this.levelDetail) return this.levelDetail.name || "";
      return "Мониторинг сети";
    },
    isBuildingPicker() {
      return this.viewMode === "building" && this.floorSummaries && this.floorSummaries.length > 0;
    },
    showGraph() {
      return !this.isBuildingPicker && this.viewNodes && Object.keys(this.viewNodes).length > 0;
    },
    graphViewKey() {
      return (this.currentLevelId || "") + ":" + (this.currentFloorId || "") + ":" + (this.viewMode || "");
    },
    navDistrictHint() {
      if (this.viewMode === "floor") {
        return "План: перетаскивание пустой области — сдвиг, колёсико — масштаб";
      }
      if (this.viewMode !== "level" || this.currentLevelId !== "district:elizovsky") return "";
      const n = Object.keys(this.viewNodes || {}).length;
      if (n !== 1) return "";
      return "Двойной клик по узлу «МЧС в районе» — населённые пункты района";
    },
    bookmarkLabel() {
      return this.currentNavLabel || this.viewTitle || "Закладка";
    },
    filteredTree() {
      return this.topologyTree || [];
    },
    currentNavLabel() {
      if (this.viewMode === "floor" && this.floorDetail) {
        return this.floorDetail.name || "Этаж";
      }
      if (this.levelDetail && this.levelDetail.name) {
        return this.levelDetail.name;
      }
      const crumbs = this.breadcrumbs || [];
      if (crumbs.length) return crumbs[crumbs.length - 1].name || "";
      return this.viewTitle || "Мониторинг";
    },
    previousNavLabel() {
      if (this.viewMode === "floor" && this.currentBuildingId) {
        const crumbs = this.breadcrumbs || [];
        for (let i = crumbs.length - 1; i >= 0; i--) {
          const c = crumbs[i];
          if (!c || c.levelType === "floor") continue;
          if (c.id === this.currentBuildingId || c.levelType === "building") {
            return c.name || "Здание";
          }
        }
        return "Здание";
      }
      const crumbs = this.breadcrumbs || [];
      if (crumbs.length >= 2) {
        let idx = crumbs.length - 2;
        const prev = crumbs[idx];
        if (prev && prev.levelType === "floor" && idx > 0) {
          return crumbs[idx - 1].name || "";
        }
        return prev ? prev.name : "";
      }
      if (this.currentLevelId && this.currentLevelId !== ROOT_LEVEL_ID) {
        return "Камчатский край";
      }
      return "";
    },
    canGoBack() {
      if (this.viewMode === "floor" && this.currentBuildingId) return true;
      const crumbs = this.breadcrumbs || [];
      if (crumbs.length >= 2) return true;
      return !!(this.currentLevelId && this.currentLevelId !== ROOT_LEVEL_ID);
    },
  },
  methods: {
    layerUrl(path) {
      if (!path) return "";
      if (/^https?:\/\//i.test(path)) return path;
      const rel = path.replace(/^layers\//, "").replace(/^\/+/, "");
      return "/js/layers/" + rel;
    },

    buildLayouts(nodes, slots) {
      const layouts = {};
      const list = slots || [];
      for (let i = 0; i < list.length; i++) {
        const s = list[i];
        if (s.nodeId && s.x != null && s.y != null) {
          layouts[s.nodeId] = { x: s.x, y: s.y };
        }
      }
      const src = nodes || {};
      Object.keys(src).forEach((id) => {
        if (layouts[id]) return;
        const n = src[id];
        if (n && n.x != null && n.y != null) {
          layouts[id] = { x: n.x, y: n.y };
        }
      });
      return layouts;
    },

    resetNavState() {
      this.viewMode = "level";
      this.currentLevelId = null;
      this.currentBuildingId = null;
      this.currentFloorId = null;
      this.levelDetail = null;
      this.floorDetail = null;
      this.breadcrumbs = [];
      this.floorSummaries = [];
      this.viewNodes = {};
      this.viewEdges = {};
      this.viewLayouts = {};
      this.backgroundUrl = "";
      this.viewTitle = "";
      this._floorCoordScale = 1;
      this.graphLayouts = { nodes: {} };
      this.navLoading = false;
      this.navError = "";
      this.topologyTree = null;
    },

    shouldSkipTopologyRefresh() {
      if (this._graphDragging) return true;
      if (this._topologyPauseUntil && Date.now() < this._topologyPauseUntil) return true;
      return false;
    },

    pauseTopologyRefresh(ms) {
      const duration = ms != null ? ms : 12000;
      this._topologyPauseUntil = Date.now() + duration;
    },

    purgeLayoutsForView(layouts) {
      const nodes = this.viewNodes || {};
      const ids = Object.keys(nodes);
      const out = {};
      ids.forEach((id) => {
        const fromLayout = layouts && layouts[id];
        const n = nodes[id];
        if (fromLayout && fromLayout.x != null) {
          out[id] = { x: fromLayout.x, y: fromLayout.y };
        } else if (n && n.x != null && n.y != null) {
          out[id] = { x: n.x, y: n.y };
        }
      });
      return out;
    },

    layoutViewKey(levelId, floorId, viewMode) {
      return [levelId || "", floorId || "", viewMode || "level"].join("|");
    },

    /** Единый ключ кэша layout/viewport для текущего экрана (этаж — по buildingId, не currentLevelId). */
    layoutViewKeyForCurrent() {
      const mode = this.viewMode || "level";
      if (mode === "floor" && this.currentFloorId) {
        const building =
          this.currentBuildingId
          || (this.floorDetail && this.floorDetail.buildingId)
          || this.currentLevelId
          || "";
        return this.layoutViewKey(building, this.currentFloorId, "floor");
      }
      if (mode === "building" && this.currentBuildingId) {
        return this.layoutViewKey(this.currentBuildingId, null, "building");
      }
      return this.layoutViewKey(this.currentLevelId, null, mode);
    },

    loadLayoutCacheFromStorage() {
      try {
        const raw = localStorage.getItem(LAYOUT_CACHE_KEY);
        this._layoutCache = raw ? JSON.parse(raw) : {};
      } catch (e) {
        this._layoutCache = {};
      }
    },

    persistLayoutCacheToStorage() {
      try {
        localStorage.setItem(LAYOUT_CACHE_KEY, JSON.stringify(this._layoutCache || {}));
      } catch (e) { /* ignore quota */ }
    },

    normalizeCacheEntry(entry) {
      if (!entry) return { nodes: {}, viewBox: null };
      if (entry.nodes && typeof entry.nodes === "object") {
        return { nodes: entry.nodes, viewBox: entry.viewBox || null };
      }
      const nodes = {};
      Object.keys(entry).forEach((k) => {
        if (k === "viewBox") return;
        const pos = entry[k];
        if (pos && pos.x != null && pos.y != null) nodes[k] = { x: pos.x, y: pos.y };
      });
      return { nodes, viewBox: entry.viewBox || null };
    },

    layoutCacheNodes(viewKey) {
      return this.normalizeCacheEntry((this._layoutCache || {})[viewKey]).nodes;
    },

    layoutCacheViewBox(viewKey) {
      return this.normalizeCacheEntry((this._layoutCache || {})[viewKey]).viewBox;
    },

    captureGraphViewport() {
      const g = this.$refs.networkGraph;
      if (!g || typeof g.getViewBox !== "function") return null;
      try {
        const vb = g.getViewBox();
        if (vb && vb.left != null && vb.right != null) {
          return { top: vb.top, bottom: vb.bottom, left: vb.left, right: vb.right };
        }
      } catch (e) { /* graph not ready */ }
      return null;
    },

    captureGraphViewportToCache(viewKey) {
      const key = viewKey || this.layoutViewKeyForCurrent();
      if (!key || key === "||") return;
      const viewBox = this.captureGraphViewport();
      if (!viewBox) return;
      const entry = this.normalizeCacheEntry((this._layoutCache || {})[key]);
      if (!this._layoutCache) this._layoutCache = {};
      this._layoutCache[key] = { nodes: entry.nodes, viewBox };
      this.persistLayoutCacheToStorage();
    },

    cacheLayoutsForView(viewKey, layouts) {
      if (!viewKey || viewKey === "||") return;
      const src = layouts || (this.graphLayouts && this.graphLayouts.nodes) || {};
      const snap = {};
      Object.keys(src).forEach((id) => {
        const pos = src[id];
        if (pos && pos.x != null && pos.y != null) snap[id] = { x: pos.x, y: pos.y };
      });
      const prev = this.normalizeCacheEntry((this._layoutCache || {})[viewKey]);
      const nodes = Object.keys(snap).length ? snap : prev.nodes;
      const viewBox = this.captureGraphViewport() || prev.viewBox;
      if (!Object.keys(nodes).length && !viewBox) return;
      if (!this._layoutCache) this._layoutCache = {};
      this._layoutCache[viewKey] = { nodes, viewBox };
      this.persistLayoutCacheToStorage();
    },

    cacheLayoutsForCurrentView() {
      const key = this.layoutViewKeyForCurrent();
      this.cacheLayoutsForView(key);
      this.captureGraphViewportToCache(key);
      this.saveLastView();
    },

    saveLastView() {
      if (!this.token) return;
      const entry = {
        levelId: this.currentLevelId || null,
        buildingId: this.currentBuildingId || null,
        floorId: this.currentFloorId || null,
        viewMode: this.viewMode || "level",
      };
      if (!entry.floorId && !entry.levelId) return;
      try {
        localStorage.setItem(LAST_VIEW_KEY, JSON.stringify(entry));
      } catch (e) { /* ignore quota */ }
    },

    restoreLastViewNavigation() {
      try {
        const raw = localStorage.getItem(LAST_VIEW_KEY);
        if (!raw) return this.goToLevel(ROOT_LEVEL_ID);
        const v = JSON.parse(raw);
        if (v && v.floorId) return this.goToFloor(v.floorId);
        if (v && v.levelId) return this.goToLevel(v.levelId);
      } catch (e) { /* ignore */ }
      return this.goToLevel(ROOT_LEVEL_ID);
    },

    mergeCachedLayouts(layouts, viewKey) {
      const nodeCache = this.layoutCacheNodes(viewKey);
      if (!nodeCache || !Object.keys(nodeCache).length) return layouts;
      const nodes = this.viewNodes || {};
      const merged = Object.assign({}, layouts);
      Object.keys(nodeCache).forEach((id) => {
        if (!nodes[id]) return;
        const pos = nodeCache[id];
        if (pos && pos.x != null && pos.y != null) {
          merged[id] = { x: pos.x, y: pos.y };
        }
      });
      return merged;
    },

    computeFloorFitViewBox(marginRatio) {
      const plan = getFloorPlanBounds();
      const layouts = (this.graphLayouts && this.graphLayouts.nodes) || {};
      let left = plan.x;
      let right = plan.x + plan.width;
      let top = plan.y;
      let bottom = plan.y + plan.height;
      Object.keys(layouts).forEach((id) => {
        const p = layouts[id];
        if (!p || p.x == null || p.y == null) return;
        left = Math.min(left, p.x);
        right = Math.max(right, p.x);
        top = Math.min(top, p.y);
        bottom = Math.max(bottom, p.y);
      });
      const w = Math.max(right - left, 1);
      const h = Math.max(bottom - top, 1);
      const m = marginRatio != null ? marginRatio : 0.08;
      const mx = w * m;
      const my = h * m;
      return { left: left - mx, right: right + mx, top: top - my, bottom: bottom + my };
    },

    restoreGraphViewOrFit(viewKey, attempt) {
      const key = viewKey || this.layoutViewKeyForCurrent();
      const tryNum = attempt != null ? attempt : 0;
      const apply = () => {
        const g = this.$refs.networkGraph;
        if (!g) {
          if (tryNum < 20) {
            setTimeout(() => this.restoreGraphViewOrFit(key, tryNum + 1), 50);
          }
          return;
        }
        const vb = this.layoutCacheViewBox(key);
        if (vb && vb.left != null && vb.right != null) {
          try {
            if (typeof g.setViewBox === "function") {
              g.setViewBox(vb);
              return;
            }
          } catch (e) { /* graph not ready */ }
        }
        if (this.viewMode === "floor" && typeof g.setViewBox === "function") {
          try {
            g.setViewBox(this.computeFloorFitViewBox(0.08));
            this.captureGraphViewportToCache(key);
          } catch (e) { /* ignore */ }
          return;
        }
        if (typeof g.fitToContents === "function") {
          g.fitToContents({ margin: "10%" }).then(() => this.captureGraphViewportToCache(key));
        }
      };
      if (tryNum === 0) {
        this.$nextTick(() => this.$nextTick(apply));
      } else {
        apply();
      }
    },

    applyLayoutsToView(layouts, viewKey) {
      layouts = this.purgeLayoutsForView(layouts);
      const floorMode = this.viewMode === "floor";
      Object.keys(layouts).forEach((id) => {
        if (this.viewNodes[id] && layouts[id]) {
          if (floorMode) {
            this.viewNodes[id].x = unscaleFloorCoord(layouts[id].x);
            this.viewNodes[id].y = unscaleFloorCoord(layouts[id].y);
          } else {
            this.viewNodes[id].x = layouts[id].x;
            this.viewNodes[id].y = layouts[id].y;
          }
        }
      });
      this.viewLayouts = layouts;
      this._suppressPositionSave = true;
      this._layoutBaseline = Object.assign({}, layouts);
      this.graphLayouts = { nodes: Object.assign({}, layouts) };
      this.$nextTick(() => {
        this._suppressPositionSave = false;
        this.restoreGraphViewOrFit(viewKey);
      });
      if (this.mergeStationMetricsIntoViewNodes) this.mergeStationMetricsIntoViewNodes();
      this.syncSelectionToView();
    },

    applyLevelView(detail) {
      this.levelDetail = detail;
      this.floorDetail = null;
      this.currentLevelId = detail.id;
      this.currentFloorId = null;
      this.breadcrumbs = detail.breadcrumbs || [];
      this.floorSummaries = detail.floorSummaries || [];
      this.viewTitle = detail.name || "";
      this.backgroundUrl = this.layerUrl(detail.background);
      this.viewNodes = Object.assign({}, detail.nodes || {});
      this.viewEdges = detail.edges || {};

      const kind = (detail.levelKind || detail.levelType || "").toUpperCase();
      if (kind === "BUILDING" && this.floorSummaries.length > 0) {
        this.viewMode = "building";
        this.currentBuildingId = detail.id;
        this.viewNodes = detail.nodes || {};
        if (!this.treeBuildingFloors) this.treeBuildingFloors = {};
        this.treeBuildingFloors[detail.id] = this.floorSummaries;
      } else {
        this.viewMode = "level";
        this.currentBuildingId = kind === "BUILDING" ? detail.id : this.currentBuildingId;
      }

      let layouts = this.buildLayouts(this.viewNodes, null);
      const viewKey = this.layoutViewKeyForCurrent();
      layouts = this.mergeCachedLayouts(layouts, viewKey);
      this.applyLayoutsToView(layouts, viewKey);
    },

    applyFloorView(detail) {
      this.floorDetail = detail;
      this.viewMode = "floor";
      this.currentFloorId = detail.floorId;
      this.currentBuildingId = detail.buildingId || this.currentBuildingId;
      this.breadcrumbs = detail.breadcrumbs || [];
      this.viewTitle = detail.name || "";
      this.backgroundUrl = this.layerUrl(detail.background);
      this.viewNodes = detail.nodes || {};
      this.viewEdges = detail.edges || {};
      const viewKey = this.layoutViewKeyForCurrent();
      let layouts = this.buildLayouts(this.viewNodes, detail.slots || []);
      layouts = this.mergeCachedLayouts(layouts, viewKey);
      layouts = scaleFloorLayouts(layouts);
      this._floorCoordScale = FLOOR_COORD_SCALE;
      this.applyLayoutsToView(layouts, viewKey);
    },

    syncSelectionToView() {
      const nodes = this.viewNodes || {};
      if (this.selectedId && nodes[this.selectedId]) {
        this.selectedNodeIds = [this.selectedId];
        return;
      }
      const ids = Object.keys(nodes);
      for (let i = 0; i < ids.length; i++) {
        const id = ids[i];
        const n = nodes[id];
        if (n && n.deviceType && this.sMap[id]) {
          this.selectedId = id;
          this.selectedNodeIds = [id];
          return;
        }
      }
      this.selectedId = null;
      this.selectedNodeIds = [];
    },

    loadTree(buildingsOnly) {
      const q = buildingsOnly ? "?buildingsWithDevicesOnly=true" : "";
      return this.api("/topology/tree" + q, { headers: this.hdr() })
        .then((tree) => { this.topologyTree = tree || []; })
        .catch(() => { this.topologyTree = []; });
    },

    fitGraphView() {
      this.restoreGraphViewOrFit(this.layoutViewKeyForCurrent());
    },

    bookmarkKey(entry) {
      return [entry.levelId || "", entry.viewMode || "", entry.floorId || "", entry.buildingId || ""].join("|");
    },

    loadLevel(levelId) {
      this.navLoading = true;
      this.navError = "";
      this.cacheLayoutsForCurrentView();
      return this.flushPendingPositionSaves().then(() => this.api("/topology/levels/" + encodeURIComponent(levelId), { headers: this.hdr() })
        .then((detail) => this.applyLevelView(detail))
        .catch((e) => {
          this.navError = "Не удалось загрузить уровень: " + (e.message || levelId);
        })
        .finally(() => { this.navLoading = false; }));
    },

    loadFloor(floorId) {
      this.navLoading = true;
      this.navError = "";
      this.cacheLayoutsForCurrentView();
      return this.flushPendingPositionSaves().then(() => this.api("/floors/" + encodeURIComponent(floorId), { headers: this.hdr() })
        .then((detail) => this.applyFloorView(detail))
        .catch((e) => {
          this.navError = "Не удалось загрузить этаж: " + (e.message || floorId);
        })
        .finally(() => { this.navLoading = false; }));
    },

    goToLevel(levelId) {
      if (!levelId) return Promise.resolve();
      return this.loadLevel(levelId);
    },

    goToFloor(floorId) {
      if (!floorId) return Promise.resolve();
      return this.loadFloor(floorId);
    },

    enterBuilding(buildingId) {
      return this.goToLevel(buildingId);
    },

    goBack() {
      this.cacheLayoutsForCurrentView();
      return this.flushPendingPositionSaves().then(() => this.goBackAfterFlush());
    },

    goBackAfterFlush() {
      if (this.viewMode === "floor" && this.currentBuildingId) {
        this.currentFloorId = null;
        this.floorDetail = null;
        return this.goToLevel(this.currentBuildingId);
      }
      const crumbs = this.breadcrumbs || [];
      if (crumbs.length >= 2) {
        const prev = crumbs[crumbs.length - 2];
        if (prev && prev.id) {
          if (prev.levelType === "floor" && this.currentBuildingId) {
            return this.goToLevel(this.currentBuildingId);
          }
          return this.goToLevel(prev.id);
        }
      }
      if (this.currentLevelId !== ROOT_LEVEL_ID) return this.goToLevel(ROOT_LEVEL_ID);
      return Promise.resolve();
    },

    onBreadcrumbClick(item) {
      if (!item || !item.id) return;
      if (item.levelType === "floor") {
        this.goToFloor(item.id);
        return;
      }
      this.goToLevel(item.id);
    },

    onNodeDblclick(payload) {
      const nodeId = typeof payload === "string" ? payload : (payload && (payload.node || payload.nodeId));
      if (!nodeId || !this.viewNodes) return;
      const node = this.viewNodes[nodeId];
      if (!node) return;
      const role = (node.nodeRole || "").toUpperCase();
      if (role === "DEVICE" && this.viewMode === "floor" && this.openDeviceEditor) {
        this.openDeviceEditor(nodeId);
        return;
      }
      const target = node.targetLevelId || node.childLayer;
      if (!target) return;
      this.goToLevel(target);
    },

    refreshCurrentView(force) {
      if (!this.token) return Promise.resolve();
      if (!force && this.shouldSkipTopologyRefresh()) return Promise.resolve();
      if (this.viewMode === "floor" && this.currentFloorId) return this.loadFloor(this.currentFloorId);
      if (this.currentLevelId) return this.loadLevel(this.currentLevelId);
      return Promise.resolve();
    },

    toggleTree() {
      this.showTree = !this.showTree;
      if (this.showTree && (!this.topologyTree || !this.topologyTree.length)) {
        this.loadTree(this.treeBuildingsOnly);
      }
    },

    onTreeNodeClick(node) {
      if (!node) return;
      const floorId = node.floorId || (node.levelKind === "FLOOR" ? node.id : null);
      if (floorId) {
        this.goToFloor(floorId);
        this.showTree = false;
        return;
      }
      if (!node.id) return;
      const kind = (node.levelKind || node.levelType || "").toUpperCase();
      if (kind === "BUILDING") this.enterBuilding(node.id);
      else this.goToLevel(node.id);
      this.showTree = false;
    },

    onTreeToggle(payload) {
      const id = payload && (payload.id || (payload.node && payload.node.id));
      if (!id) return;
      if (!this.treeExpanded) this.treeExpanded = {};
      this.treeExpanded[id] = !this.treeExpanded[id];
    },

    loadTreeBuildingFloors(buildingId) {
      if (!buildingId) return Promise.resolve();
      if (this.treeBuildingFloors && this.treeBuildingFloors[buildingId]) {
        return Promise.resolve();
      }
      if (buildingId === this.currentBuildingId && this.floorSummaries && this.floorSummaries.length) {
        if (!this.treeBuildingFloors) this.treeBuildingFloors = {};
        this.treeBuildingFloors[buildingId] = this.floorSummaries;
        return Promise.resolve();
      }
      this.treeFloorsLoading = buildingId;
      return this.api("/topology/levels/" + encodeURIComponent(buildingId), { headers: this.hdr() })
        .then((detail) => {
          if (!this.treeBuildingFloors) this.treeBuildingFloors = {};
          this.treeBuildingFloors[buildingId] = detail.floorSummaries || [];
        })
        .catch(() => {
          if (!this.treeBuildingFloors) this.treeBuildingFloors = {};
          this.treeBuildingFloors[buildingId] = [];
        })
        .finally(() => {
          if (this.treeFloorsLoading === buildingId) this.treeFloorsLoading = "";
        });
    },

    loadBookmarks() {
      try {
        const raw = localStorage.getItem(BOOKMARKS_KEY);
        const parsed = raw ? JSON.parse(raw) : [];
        const seen = new Set();
        this.bookmarks = (parsed || []).filter((b) => {
          const k = this.bookmarkKey(b);
          if (seen.has(k)) return false;
          seen.add(k);
          return true;
        });
        localStorage.setItem(BOOKMARKS_KEY, JSON.stringify(this.bookmarks));
      } catch (e) {
        this.bookmarks = [];
      }
    },

    saveBookmark() {
      const entry = {
        label: this.bookmarkLabel,
        levelId: this.currentLevelId,
        buildingId: this.currentBuildingId,
        floorId: this.currentFloorId,
        viewMode: this.viewMode,
      };
      const key = this.bookmarkKey(entry);
      this.bookmarks = (this.bookmarks || []).filter((b) => this.bookmarkKey(b) !== key);
      this.bookmarks.unshift(entry);
      if (this.bookmarks.length > 30) this.bookmarks = this.bookmarks.slice(0, 30);
      localStorage.setItem(BOOKMARKS_KEY, JSON.stringify(this.bookmarks));
    },

    openBookmark(bm) {
      if (!bm) return Promise.resolve();
      let chain = Promise.resolve();
      if (bm.floorId) chain = chain.then(() => this.goToFloor(bm.floorId));
      else if (bm.levelId) chain = chain.then(() => this.goToLevel(bm.levelId));
      return chain;
    },
  },
};
</script>

<template><span style="display:none" aria-hidden="true" /></template>
