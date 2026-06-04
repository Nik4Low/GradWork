<template>
  <image
    v-if="href"
    :href="href"
    :x="bounds.x"
    :y="bounds.y"
    :width="bounds.width"
    :height="bounds.height"
    preserveAspectRatio="xMidYMid meet"
    opacity="0.92"
    class="graph-floor-plan-image"
  />
</template>

<script>
import { getFloorPlanBounds } from "../constants/floorPlan.js";

export default {
  name: "GraphFloorBackground",
  props: {
    href: { type: String, default: "" },
  },
  computed: {
    bounds() {
      return getFloorPlanBounds();
    },
  },
};
</script>
