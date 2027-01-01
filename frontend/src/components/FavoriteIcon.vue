<template>
  <svg class="fav-icon" :class="{ filled }" viewBox="0 0 24 24" aria-hidden="true">
    <path d="M6.4 3.6h11.2c1 0 1.8.8 1.8 1.8v15.2L12 16.4l-7.4 4.2V5.4c0-1 .8-1.8 1.8-1.8z" />
  </svg>
</template>

<script setup>
defineProps({ filled: { type: Boolean, default: false } })
</script>

<style scoped>
.fav-icon {
  display: inline-block;
  width: 1em;
  height: 1em;
  vertical-align: -0.125em;
  transition: transform 0.2s ease;
}

.fav-icon path {
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linejoin: round;
}

/* 收藏后填充并轻微放大，与点赞的动效一致 */
.fav-icon.filled path {
  fill: currentColor;
  stroke: currentColor;
}

.fav-icon.filled {
  transform: translateY(-1px) scale(1.06);
}
</style>
