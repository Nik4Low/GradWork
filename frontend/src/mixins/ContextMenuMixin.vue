<script>

import { ROOT_LEVEL_ID } from "./ApiMixin.vue";
import {
  DEFAULT_DEVICE_LABEL_COLOR,
  FA_FONT_FAMILY,
  defaultIconForDeviceType,
  resolveDeviceLabelColor,
} from "../constants/deviceIcons.js";
import { scaleFloorCoord, unscaleFloorCoord } from "../constants/floorPlan.js";



export default {

  data() {

    return {

      contextMenu: {

        visible: false,

        type: null,

        targetId: null,

        position: { x: 0, y: 0 },

        graphPoint: null,

      },

      editorModal: {
        visible: false,
        isNew: false,
        mode: "nav",
        form: {},
      },

      editorErr: "",

    };

  },



  computed: {

    contextMenuItems() {

      if (!this.contextMenu.visible) return [];

      return this.generateContextMenuItems();

    },



    editorModalTitle() {
      if (this.editorModal.mode === "device") {
        return this.editorModal.isNew ? "Новое устройство" : "Внешний вид устройства";
      }
      if (this.editorModal.isNew) return "Новый навигационный узел";
      return "Редактирование узла";
    },

    canEditNavTopology() {
      return this.viewMode === "level" && !!this.currentLevelId;
    },

    canEditDeviceStyle() {
      return this.viewMode === "floor" && !!this.currentFloorId;
    },

    graphEventHandlers() {
      return {
        "node:click": (ev) => {
          const id = ev && ev.node;
          if (id) this.onGraphNodeClick(id);
        },
        "node:dblclick": (ev) => {
          const id = ev && ev.node;
          if (id) this.onNodeDblclick(id);
        },
        "node:contextmenu": (ev) => this.onNodeContextMenu(ev),
        "view:contextmenu": (ev) => this.onViewContextMenu(ev),
        "node:dragstart": (layouts) => this.onNodeDragStart(layouts),
        "node:dragend": (layouts) => this.onNodeDragEnd(layouts),
        "view:zoom": () => this.scheduleViewportCapture(),
        "view:pan": () => this.scheduleViewportCapture(),
      };
    },
  },



  mounted() {

    this._hideCtxMenu = () => this.hideContextMenu();

    document.addEventListener("click", this._hideCtxMenu);

  },



  beforeUnmount() {

    document.removeEventListener("click", this._hideCtxMenu);

  },



  methods: {
    hideContextMenu() {

      this.contextMenu.visible = false;

    },



    onViewContextMenu(ev) {
      if (!this.canEditNavTopology) return;

      if (ev && ev.event) ev.event.preventDefault();

      const e = ev && ev.event;

      this.contextMenu = {

        visible: true,

        type: "view",

        targetId: null,

        position: { x: e ? e.clientX : 0, y: e ? e.clientY : 0 },

        graphPoint: this.clientToGraphPoint(e),

      };

    },



    onNodeContextMenu(ev) {
      if (ev && ev.event) ev.event.preventDefault();

      const nodeId = ev && ev.node;
      if (!nodeId) return;

      const n = (this.viewNodes || {})[nodeId];
      if (!n) return;

      const role = (n.nodeRole || "").toUpperCase();
      if (role === "NAV" && !this.canEditNavTopology) return;
      if (role === "DEVICE" && !this.canEditDeviceStyle) return;
      if (role !== "NAV" && role !== "DEVICE") return;



      this.selectedId = nodeId;

      this.selectedNodeIds = [nodeId];

      const e = ev.event;

      this.contextMenu = {

        visible: true,

        type: "node",

        targetId: nodeId,

        position: { x: e.clientX, y: e.clientY },

        graphPoint: null,

      };

    },



    clientToGraphPoint(event) {

      const graph = this.$refs.networkGraph;

      if (!graph || !event) return { x: 400, y: 300 };

      const rect = graph.$el.getBoundingClientRect();

      const domX = Math.max(0, event.clientX - rect.left);

      const domY = Math.max(0, event.clientY - rect.top);

      try {

        const pt = graph.translateFromDomToSvgCoordinates({ x: domX, y: domY });

        if (pt && !isNaN(pt.x) && !isNaN(pt.y)) return pt;

      } catch (err) {

        /* graph not ready */

      }

      return { x: domX, y: domY };

    },



    generateContextMenuItems() {

      const items = [];

      const { type, targetId } = this.contextMenu;



      if (type === "view") {
        items.push({ label: "Добавить узел", action: () => this.openNewNavNodeEditor() });
      } else if (type === "node" && targetId) {
        const n = (this.viewNodes || {})[targetId];
        const role = (n && n.nodeRole || "").toUpperCase();
        if (role === "DEVICE") {
          items.push({ label: "Внешний вид", action: () => this.openDeviceEditor(targetId) });
        } else {
          items.push({ label: "Редактировать", action: () => this.openNavNodeEditor(targetId) });
          items.push({ label: "Переименовать", action: () => this.renameNavNode(targetId) });
          items.push({ divider: true });
          items.push({ label: "Удалить", action: () => this.deleteNavNode(targetId) });
        }
      }

      return items;

    },



    openNewNavNodeEditor() {

      const pt = this.contextMenu.graphPoint || { x: 400, y: 300 };

      this.editorModal = {
        visible: true,
        isNew: true,
        mode: "nav",
        form: {

          id: "",

          name: "",

          targetLevelId: "",

          shape: "circle",

          color: "#E85D04",

          size: 8,

          x: pt.x,

          y: pt.y,

        },

      };

      this.editorErr = "";

      this.hideContextMenu();

    },



    openNavNodeEditor(nodeId) {

      const sel = (this.viewNodes || {})[nodeId];

      if (!sel) return;

      this.editorModal = {
        visible: true,
        isNew: false,
        mode: "nav",
        form: {
          id: nodeId,
          name: sel.name || "",
          targetLevelId: sel.targetLevelId || sel.childLayer || "",
          shape: sel.shape || "circle",
          color: sel.color || "#E85D04",
          size: sel.size || 8,
          x: this.layoutPosForNode(nodeId).x,
          y: this.layoutPosForNode(nodeId).y,
        },
      };

      this.editorErr = "";
      this.hideContextMenu();
    },

    openDeviceEditor(nodeId) {
      const sel = (this.viewNodes || {})[nodeId];
      if (!sel) return;
      this.editorModal = {
        visible: true,
        isNew: false,
        mode: "device",
        form: {
          id: nodeId,
          name: sel.name || sel.stationName || "",
          deviceType: sel.deviceType || "",
          shape: sel.shape || "circle",
          color: sel.color || "#1B4965",
          size: sel.size != null ? sel.size : 10,
          icon: sel.icon || defaultIconForDeviceType(sel.deviceType),
          hideIcon: !!sel.hideIcon,
          fontFamily: sel.fontFamily || FA_FONT_FAMILY,
          labelColor: resolveDeviceLabelColor(sel),
          fontSize: sel.fontSize != null ? sel.fontSize : (sel.size || 10),
        },
      };
      this.editorErr = "";
      this.hideContextMenu();
    },



    layoutPosForNode(nodeId) {
      const gl = this.graphLayouts && this.graphLayouts.nodes && this.graphLayouts.nodes[nodeId];
      if (gl && gl.x != null && gl.y != null) return { x: gl.x, y: gl.y };
      const sel = (this.viewNodes || {})[nodeId];
      if (sel && sel.x != null && sel.y != null) {
        if (this.viewMode === "floor") {
          return { x: scaleFloorCoord(sel.x), y: scaleFloorCoord(sel.y) };
        }
        return { x: sel.x, y: sel.y };
      }
      return { x: 400, y: 300 };
    },

    layoutDbPosFromGraph(x, y) {
      if (this.viewMode === "floor") {
        return { x: unscaleFloorCoord(x), y: unscaleFloorCoord(y) };
      }
      return { x, y };
    },

    flushPendingPositionSaves() {
      const ids = new Set();
      if (this._posTimers) Object.keys(this._posTimers).forEach((id) => ids.add(id));
      if (this._pendingPos) Object.keys(this._pendingPos).forEach((id) => ids.add(id));
      if (!ids.size) return Promise.resolve();
      const jobs = [];
      ids.forEach((nodeId) => {
        if (this._posTimers && this._posTimers[nodeId]) {
          clearTimeout(this._posTimers[nodeId]);
          delete this._posTimers[nodeId];
        }
        const graphPos = (this._pendingPos && this._pendingPos[nodeId])
          || this.layoutPosForNode(nodeId);
        if (graphPos.x == null || graphPos.y == null) return;
        const dbPos = this.layoutDbPosFromGraph(graphPos.x, graphPos.y);
        jobs.push(
          this.api("/nodes/" + encodeURIComponent(nodeId) + "/position", {
            method: "PUT",
            headers: this.hdr(),
            body: JSON.stringify(dbPos),
          }).then(() => {
            const n = (this.viewNodes || {})[nodeId];
            if (n) { n.x = dbPos.x; n.y = dbPos.y; }
            if (!this._layoutBaseline) this._layoutBaseline = {};
            this._layoutBaseline[nodeId] = { x: graphPos.x, y: graphPos.y };
          })
        );
      });
      if (this._pendingPos) this._pendingPos = {};
      return Promise.all(jobs).then(() => {
        if (this.cacheLayoutsForCurrentView) this.cacheLayoutsForCurrentView();
      }).catch((e) => {
        this.navError = "Не удалось сохранить позиции: " + (e && e.message ? e.message : "");
      });
    },

    closeEditorModal() {

      this.editorModal.visible = false;

      this.editorErr = "";

    },



    saveEditorModal(form) {

      const f = form || this.editorModal.form || {};

      if (!f.name) {

        this.editorErr = "Укажите название";

        return;

      }

      if (this.editorModal.isNew && !f.targetLevelId) {

        this.editorErr = "Укажите целевой уровень (id)";

        return;

      }



      this.saving = true;

      this.editorErr = "";



      if (f.id) {
        const isDevice = this.editorModal.mode === "device";
        const body = {
          name: f.name,
          shape: f.shape,
          color: f.color,
          size: parseInt(f.size, 10) || (isDevice ? 10 : 8),
          draggable: true,
        };
        if (isDevice) {
          body.icon = f.icon || "";
          body.hideIcon = !!f.hideIcon;
          body.fontFamily = f.fontFamily || FA_FONT_FAMILY;
          body.fontColor = f.labelColor || DEFAULT_DEVICE_LABEL_COLOR;
          body.fontSize = parseInt(f.fontSize, 10) || parseInt(f.size, 10) || 10;
        }

        const pos = this.layoutPosForNode(f.id);
        const baseline = (this._layoutBaseline || {})[f.id];
        const posChanged = !baseline
          || Math.abs((baseline.x || 0) - pos.x) > 0.5
          || Math.abs((baseline.y || 0) - pos.y) > 0.5;

        let chain = this.api("/nodes/" + encodeURIComponent(f.id), {
          method: "PUT",
          headers: this.hdr(),
          body: JSON.stringify(body),
        });
        if (posChanged) {
          const dbPos = this.layoutDbPosFromGraph(pos.x, pos.y);
          chain = chain.then(() => this.api("/nodes/" + encodeURIComponent(f.id) + "/position", {
            method: "PUT",
            headers: this.hdr(),
            body: JSON.stringify(dbPos),
          }));
        }
        chain
          .then(() => {
            this.closeEditorModal();
            return this.refreshCurrentView(true);
          })
          .catch(() => { this.editorErr = "Ошибка сохранения"; })

          .finally(() => { this.saving = false; });

        return;

      }



      const createBody = {

        name: f.name,

        nodeRole: "NAV",

        targetLevelId: f.targetLevelId,

        levelId: this.currentLevelId || ROOT_LEVEL_ID,

        shape: f.shape,

        color: f.color,

        size: parseInt(f.size, 10) || 8,

        x: f.x,

        y: f.y,

      };

      this.api("/nodes", {

        method: "POST",

        headers: this.hdr(),

        body: JSON.stringify(createBody),

      })

        .then(() => {

          this.closeEditorModal();

          return this.refreshCurrentView(true);

        })

        .catch(() => { this.editorErr = "Ошибка создания"; })

        .finally(() => { this.saving = false; });

    },



    renameNavNode(nodeId) {

      const sel = (this.viewNodes || {})[nodeId];

      if (!sel) return;

      const name = prompt("Новое название:", sel.name || "");

      if (!name || name.trim() === sel.name) {

        this.hideContextMenu();

        return;

      }

      this.api("/nodes/" + encodeURIComponent(nodeId), {

        method: "PUT",

        headers: this.hdr(),

        body: JSON.stringify({ name: name.trim() }),

      })

        .then(() => this.refreshCurrentView(true))

        .catch(() => alert("Ошибка переименования"))

        .finally(() => this.hideContextMenu());

    },



    deleteNavNode(nodeId) {

      const id = nodeId || this.selectedId;

      if (!id) return;

      if (!confirm("Удалить навигационный узел?")) {

        this.hideContextMenu();

        return;

      }

      this.api("/nodes/" + encodeURIComponent(id), {

        method: "DELETE",

        headers: this.hdr(),

      })

        .then(() => {

          if (this.selectedId === id) {

            this.selectedId = null;

            this.selectedNodeIds = [];

          }

          return this.refreshCurrentView(true);

        })

        .catch(() => alert("Ошибка удаления"))

        .finally(() => this.hideContextMenu());

    },



    onNodeDragStart(layouts) {
      this._graphDragging = true;
      this._draggedNodeIds = layouts ? Object.keys(layouts) : [];
    },

    resolveLayoutPositions(layouts) {
      if (layouts && Object.keys(layouts).length > 0) {
        return layouts;
      }
      const gl = this.graphLayouts && this.graphLayouts.nodes;
      if (gl && Object.keys(gl).length > 0) {
        return gl;
      }
      return {};
    },

    persistLayoutPositions(layouts) {
      if (this._suppressPositionSave) return;
      const positions = this.resolveLayoutPositions(layouts);
      const nodes = this.viewNodes || {};
      const floorMode = this.viewMode === "floor";
      const ids = this._draggedNodeIds && this._draggedNodeIds.length
        ? this._draggedNodeIds
        : Object.keys(positions);
      ids.forEach((id) => {
        const pos = positions[id];
        if (!pos || pos.x == null || pos.y == null) return;
        const n = nodes[id];
        if (!n) return;
        const role = (n.nodeRole || "").toUpperCase();
        if (n.draggable === false) return;
        if (floorMode && role !== "DEVICE") return;
        if (!floorMode && role !== "NAV") return;
        const prev = (this._layoutBaseline || {})[id];
        if (prev && Math.abs(prev.x - pos.x) < 0.5 && Math.abs(prev.y - pos.y) < 0.5) return;
        const sx = floorMode ? unscaleFloorCoord(pos.x) : pos.x;
        const sy = floorMode ? unscaleFloorCoord(pos.y) : pos.y;
        this.schedulePositionSave(id, sx, sy, pos.x, pos.y);
        if (!this._layoutBaseline) this._layoutBaseline = {};
        this._layoutBaseline[id] = { x: pos.x, y: pos.y };
      });
      if (this.cacheLayoutsForCurrentView) this.cacheLayoutsForCurrentView();
    },

    scheduleViewportCapture() {
      if (this._graphDragging) return;
      if (this._viewCaptureTimer) clearTimeout(this._viewCaptureTimer);
      this._viewCaptureTimer = setTimeout(() => {
        if (this.captureGraphViewportToCache) this.captureGraphViewportToCache(this.layoutViewKeyForCurrent());
      }, 300);
    },

    onNodeDragEnd(layouts) {
      this._graphDragging = false;
      this.pauseTopologyRefresh(15000);
      this.persistLayoutPositions(layouts);
      this._draggedNodeIds = [];
      this.$nextTick(() => {
        if (this.cacheLayoutsForCurrentView) this.cacheLayoutsForCurrentView();
      });
    },

    onGraphLayoutsUpdated() {
      if (!this._graphDragging || this._suppressPositionSave) return;
      this.persistLayoutPositions(this.graphLayouts && this.graphLayouts.nodes);
    },

    schedulePositionSave(nodeId, dbX, dbY, graphX, graphY) {
      if (this._suppressPositionSave || !nodeId || dbX == null || dbY == null) return;
      this.pauseTopologyRefresh(15000);
      const gx = graphX != null ? graphX : dbX;
      const gy = graphY != null ? graphY : dbY;
      if (!this._pendingPos) this._pendingPos = {};
      this._pendingPos[nodeId] = { x: gx, y: gy };
      if (!this._posTimers) this._posTimers = {};
      if (this._posTimers[nodeId]) clearTimeout(this._posTimers[nodeId]);
      this._posTimers[nodeId] = setTimeout(() => {
        if (this._pendingPos) delete this._pendingPos[nodeId];
        this.api("/nodes/" + encodeURIComponent(nodeId) + "/position", {
          method: "PUT",
          headers: this.hdr(),
          body: JSON.stringify({ x: dbX, y: dbY }),
        })
          .then(() => {
            const n = (this.viewNodes || {})[nodeId];
            if (n) {
              n.x = dbX;
              n.y = dbY;
            }
            if (!this._layoutBaseline) this._layoutBaseline = {};
            this._layoutBaseline[nodeId] = { x: gx, y: gy };
            if (this.cacheLayoutsForCurrentView) this.cacheLayoutsForCurrentView();
            this.pauseTopologyRefresh(20000);
          })
          .catch((e) => {
            const msg = e && e.message ? e.message : String(e);
            console.warn("position save failed:", nodeId, msg);
            this.navError = "Не удалось сохранить позицию узла";
          });
      }, 400);
    },

  },

};

</script>



<template><span style="display:none" aria-hidden="true" /></template>

