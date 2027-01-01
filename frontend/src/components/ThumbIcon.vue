<template>
  <svg class="thumb-icon" :class="{ filled }" viewBox="0 0 24 24" aria-hidden="true">
    <path d="M7 10.4 11 3.8c.4-.6 1-.9 1.7-.9 1.3 0 2.2 1 1.9 2.3l-.9 3.7h4.7c1.5 0 2.5 1.3 2.2 2.7l-1.4 5.7A3.3 3.3 0 0 1 15.9 20H7z" />
    <path d="M3 10.2h2.7V20H3z" />
  </svg>
</template>

<script setup>
defineProps({ filled: { type: Boolean, default: false } })
</script>

<style scoped>
.thumb-icon {
  display: block;
  width: 1em;
  height: 1em;
}

.thumb-icon path {
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linejoin: round;
}

.thumb-icon.filled path {
  fill: currentColor;
  stroke: currentColor;
}
</style>
