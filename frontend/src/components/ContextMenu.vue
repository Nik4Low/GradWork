<template>
  <div
    v-if="visible"
    class="context-menu"
    :style="{ left: position.x + 'px', top: position.y + 'px' }"
    @click.stop
  >
    <template v-for="(item, index) in items" :key="index">
      <div v-if="item.divider" class="menu-divider" />
      <div
        v-else
        class="menu-item"
        :class="{ disabled: item.disabled }"
        @click="!item.disabled && item.action && item.action()"
      >
        {{ item.label }}
      </div>
    </template>
  </div>
</template>

<script>
export default {
  name: "ContextMenu",
  props: {
    visible: { type: Boolean, default: false },
    items: { type: Array, default: () => [] },
    position: { type: Object, default: () => ({ x: 0, y: 0 }) },
  },
};
</script>
