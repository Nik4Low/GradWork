<template>

  <g :transform="`translate(${-width / 2}, ${-height / 2})`">

    <circle

      v-if="!isRoom"

      class="graph-device-hit"

      :cx="cx"

      :cy="iconCy"

      :r="hitRadius"

      fill="rgba(0,0,0,0.001)"

      stroke="none"

    />

    <rect

      v-else

      class="graph-device-hit"

      x="0"

      y="0"

      :width="width"

      :height="height"

      fill="rgba(0,0,0,0.001)"

      stroke="none"

    />



    <rect

      v-if="isRoom"

      x="0"

      y="0"

      :width="width"

      :height="height"

      rx="4"

      class="graph-room-svg"

    />

    <text

      v-if="isRoom"

      :x="cx"

      :y="height / 2"

      text-anchor="middle"

      dominant-baseline="middle"

      class="graph-room-label-svg"

      :font-size="roomFontSize"

      :fill="labelColor"

    >{{ node.name }}</text>



    <template v-else>

      <circle

        v-if="shapeCircle"

        :cx="cx"

        :cy="iconCy"

        :r="iconDim / 2"

        :fill="fillColor"

        stroke="#003049"

        stroke-width="1.5"

      />

      <rect

        v-else

        :x="cx - iconDim / 2"

        :y="iconCy - iconDim / 2"

        :width="iconDim"

        :height="iconDim"

        rx="4"

        :fill="fillColor"

        stroke="#003049"

        stroke-width="1.5"

      />

      <image

        v-if="showIcon && iconHref"

        :href="iconHref"

        :x="cx - iconDim / 2 + iconPad"

        :y="iconCy - iconDim / 2 + iconPad"

        :width="iconDim - iconPad * 2"

        :height="iconDim - iconPad * 2"

        preserveAspectRatio="xMidYMid meet"

      />

      <text

        :x="cx"

        :y="labelY"

        text-anchor="middle"

        class="graph-device-label-svg"

        :font-size="labelFontSize"

        :fill="labelColor"

      >{{ node.name }}</text>

    </template>

  </g>

</template>



<script>

import { resolveDeviceIconSvg, resolveDeviceLabelColor } from "../constants/deviceIcons.js";



export default {

  name: "GraphDeviceNode",

  props: {

    nodeId: { type: String, required: true },

    viewNodes: { type: Object, default: () => ({}) },

    sMap: { type: Object, default: () => ({}) },

  },

  computed: {

    node() {

      return this.viewNodes[this.nodeId] || {};

    },

    role() {

      return (this.node.nodeRole || "").toUpperCase();

    },

    isRoom() {

      return this.role === "ROOM";

    },

    sizePx() {

      const s = Number(this.node.size);

      return Number.isFinite(s) && s > 0 ? s : 10;

    },

    width() {

      if (this.isRoom) return Math.max(36, 48);

      return Math.max(28, this.sizePx * 2 + 8);

    },

    height() {

      if (this.isRoom) return Math.max(22, 28);

      return Math.max(36, this.sizePx * 2 + 22);

    },

    cx() {

      return this.width / 2;

    },

    iconCy() {

      return this.isRoom ? this.height / 2 : Math.max(this.iconDim / 2 + 2, this.sizePx);

    },

    iconDim() {

      return Math.max(14, this.sizePx * 2);

    },

    iconPad() {

      return Math.max(2, this.iconDim * 0.18);

    },

    hitRadius() {

      return Math.max(this.iconDim / 2 + 4, 10);

    },

    labelY() {

      return this.iconCy + this.iconDim / 2 + 8;

    },

    labelFontSize() {

      return Math.max(8, 9);

    },

    roomFontSize() {

      return Math.max(9, 10);

    },

    labelColor() {

      return resolveDeviceLabelColor(this.node);

    },

    shapeCircle() {

      return (this.node.shape || "circle") !== "rect";

    },

    showIcon() {

      return !this.node.hideIcon && !!this.iconHref;

    },

    iconHref() {

      return resolveDeviceIconSvg(this.node);

    },

    statusColor() {

      const st = this.sMap[this.nodeId];

      if (st && (st.status || "").toLowerCase() === "online") return "#1B4965";

      return "#C8102E";

    },

    fillColor() {

      return this.node.color || this.statusColor;

    },

  },

};

</script>


