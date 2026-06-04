<script>
const GEO_KIND_LABELS = {
  REGION: "Регион",
  DISTRICT: "Район",
  SETTLEMENT: "Населённый пункт",
  SITE: "Площадка",
  BUILDING: "Здание",
  LAYER: "Уровень",
};

const CHILD_COUNT_LABELS = {
  REGION: { key: "DISTRICT", label: "Районов" },
  DISTRICT: { key: "SETTLEMENT", label: "Населённых пунктов" },
  SETTLEMENT: { key: "BUILDING", label: "Зданий" },
  BUILDING: { key: "FLOOR", label: "Этажей" },
};

export default {
  computed: {
    selectedViewNode() {
      if (!this.selectedId || !this.viewNodes) return null;
      return this.viewNodes[this.selectedId] || null;
    },

    isSelectedDevice() {
      const vn = this.selectedViewNode;
      if (!vn) return false;
      const role = (vn.nodeRole || "").toUpperCase();
      if (role === "DEVICE") return true;
      if (role === "NAV" || role === "ROOM") return false;
      return !!vn.deviceType;
    },

    isSelectedGeoNode() {
      const vn = this.selectedViewNode;
      if (!vn) return false;
      return (vn.nodeRole || "").toUpperCase() === "NAV";
    },

    geoPanelInfo() {
      const vn = this.selectedViewNode;
      if (!vn) return null;
      const targetId = vn.targetLevelId || vn.childLayer || "";
      const treeNode = targetId ? this.findTopologyTreeNode(targetId) : null;
      const kind = ((treeNode && treeNode.levelKind) || "").toUpperCase();
      const title = (treeNode && treeNode.name) || vn.name || "—";
      const levelLabel = GEO_KIND_LABELS[kind] || "Географический узел";
      const childSpec = CHILD_COUNT_LABELS[kind];
      let childCount = null;
      let childLabel = "";
      if (childSpec && targetId) {
        childCount = this.countTopologyChildren(targetId, childSpec.key);
        childLabel = childSpec.label;
      }
      if (kind === "BUILDING" && this.currentBuildingId === targetId && this.floorSummaries) {
        childCount = this.floorSummaries.length;
        childLabel = "Этажей";
      }
      return {
        title,
        levelLabel,
        targetLevelId: targetId,
        childCount,
        childLabel,
        deviceCount: treeNode && treeNode.deviceCount != null ? treeNode.deviceCount : null,
      };
    },
  },

  watch: {
    selectedId(id) {
      if (!id || !this.isSelectedGeoNode) return;
      if (!this.topologyTree || !this.topologyTree.length) {
        this.loadTree && this.loadTree(false);
      }
    },
  },

  methods: {
    findTopologyTreeNode(levelId, nodes) {
      if (!levelId) return null;
      const list = nodes != null ? nodes : (this.topologyTree || []);
      for (let i = 0; i < list.length; i++) {
        const n = list[i];
        if (n.id === levelId) return n;
        const nested = this.findTopologyTreeNode(levelId, n.children);
        if (nested) return nested;
      }
      return null;
    },

    countTopologyChildren(parentLevelId, childKind) {
      const parent = this.findTopologyTreeNode(parentLevelId);
      if (!parent || !parent.children) return 0;
      const want = (childKind || "").toUpperCase();
      if (want === "FLOOR") return 0;
      let n = 0;
      for (let i = 0; i < parent.children.length; i++) {
        const ch = parent.children[i];
        if ((ch.levelKind || "").toUpperCase() === want) n++;
      }
      return n;
    },
  },
};
</script>

<template><span style="display:none" aria-hidden="true" /></template>
