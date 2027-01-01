<template>
  <svg class="seal-icon" :style="{ width: size + 'px', height: size + 'px' }" viewBox="0 0 24 24" aria-hidden="true">
    <path
      d="m23 12-2.44-2.79.34-3.69-3.61-.82-1.89-3.2L12 2.96 8.6 1.5 6.71 4.69 3.1 5.5l.34 3.7L1 12l2.44 2.79-.34 3.7 3.61.82L8.6 22.5l3.4-1.47 3.4 1.46 1.89-3.19 3.61-.82-.34-3.69zm-13.62 4.01L7 13.61a.996.996 0 0 1 0-1.41l.07-.07c.39-.39 1.03-.39 1.42 0l1.61 1.62 5.15-5.16c.39-.39 1.03-.39 1.42 0l.07.07c.39.39.39 1.02 0 1.41l-5.92 5.94c-.41.39-1.04.39-1.44 0"
      fill="currentColor"
    />
  </svg>
</template>

<script setup>
defineProps({
  size: { type: [Number, String], default: 16 }
})
</script>

<style scoped>
.seal-icon {
  flex: none;
  display: block;
}
</style>
