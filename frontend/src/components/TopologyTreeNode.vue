<template>
  <div class="tree-group">
    <div class="tree-row" :style="{ paddingLeft: depth * 14 + 'px' }">
      <button
        v-if="showToggle"
        type="button"
        class="tree-toggle"
        :aria-expanded="isExpanded"
        :title="isExpanded ? 'Свернуть' : 'Развернуть'"
        @click.stop="onToggle"
      >
        <span class="tree-chevron" :class="{ open: isExpanded }">▸</span>
      </button>
      <span v-else class="tree-toggle-spacer" />
      <button type="button" class="tree-node-btn tree-node-label" @click="onSelect">
        {{ node.name }}
        <span v-if="node.deviceCount" class="tree-devices"> ({{ node.deviceCount }})</span>
      </button>
    </div>
    <div v-if="isExpanded && childNodes.length" class="tree-children">
      <TopologyTreeNode
        v-for="child in childNodes"
        :key="childKey(child)"
        :node="child"
        :depth="depth + 1"
        :expanded-map="expandedMap"
        :floors-by-building="floorsByBuilding"
        :loading-building-id="loadingBuildingId"
        @toggle="$emit('toggle', $event)"
        @select="$emit('select', $event)"
        @load-floors="$emit('load-floors', $event)"
      />
    </div>
  </div>
</template>

<script>
export default {
  name: "TopologyTreeNode",

  props: {
    node: { type: Object, required: true },
    depth: { type: Number, default: 0 },
    expandedMap: { type: Object, default: () => ({}) },
    floorsByBuilding: { type: Object, default: () => ({}) },
    loadingBuildingId: { type: String, default: "" },
  },

  emits: ["toggle", "select", "load-floors"],

  computed: {
    nodeId() {
      return this.node.id || this.node.floorId || "";
    },
    kind() {
      return (this.node.levelKind || this.node.levelType || "").toUpperCase();
    },
    isBuilding() {
      return this.kind === "BUILDING";
    },
    isFloor() {
      return this.kind === "FLOOR" || !!this.node.floorId;
    },
    hierarchyChildren() {
      return (this.node.children && this.node.children.length) ? this.node.children : [];
    },
    floorChildren() {
      if (!this.isBuilding) return [];
      const floors = this.floorsByBuilding[this.nodeId];
      if (!floors || !floors.length) return [];
      return floors.map((f) => ({
        id: f.floorId,
        floorId: f.floorId,
        name: f.name,
        levelKind: "FLOOR",
        deviceCount: f.deviceCount,
        parentId: this.nodeId,
      }));
    },
    childNodes() {
      if (this.isBuilding && this.isExpanded) {
        const floors = this.floorChildren;
        if (floors.length) return floors;
      }
      return this.hierarchyChildren;
    },
    hasHierarchyChildren() {
      return this.hierarchyChildren.length > 0;
    },
    showToggle() {
      if (this.isFloor) return false;
      if (this.hasHierarchyChildren) return true;
      if (this.isBuilding) return true;
      return false;
    },
    isExpanded() {
      return !!this.expandedMap[this.nodeId];
    },
  },

  methods: {
    childKey(child) {
      return child.floorId || child.id || child.name;
    },
    onToggle() {
      this.$emit("toggle", { id: this.nodeId, node: this.node });
      if (this.isBuilding && !this.floorsByBuilding[this.nodeId] && this.loadingBuildingId !== this.nodeId) {
        this.$emit("load-floors", this.nodeId);
      }
    },
    onSelect() {
      this.$emit("select", this.node);
    },
  },
};
</script>
