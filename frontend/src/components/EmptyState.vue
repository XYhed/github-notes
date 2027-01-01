<template>
  <div class="empty-state" :class="{ compact }">
    <span class="empty-illustration">
      <el-icon><component :is="icon" /></el-icon>
    </span>
    <h4 v-if="title" class="empty-title">{{ title }}</h4>
    <p v-if="description" class="empty-desc">{{ description }}</p>
    <div v-if="$slots.default" class="empty-actions">
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({
  icon: { type: String, default: 'Search' },
  title: { type: String, default: '' },
  description: { type: String, default: '' },
  compact: { type: Boolean, default: false }
})
</script>

<style scoped>
.empty-state {
  width: 100%;
  padding: 44px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  color: var(--muted);
}

.empty-illustration {
  display: grid;
  place-items: center;
  width: 88px;
  height: 88px;
  margin-bottom: 16px;
  border-radius: 50%;
  background: linear-gradient(160deg, #fdf3ea, #f7e8dc);
  color: #d9b9a2;
  box-shadow: inset 0 0 0 1px rgba(214, 186, 164, 0.35);
}

.empty-illustration .el-icon {
  font-size: 40px;
}

.empty-title {
  margin: 0;
  color: var(--ink);
  font-size: 17px;
  font-weight: 600;
  line-height: 1.5;
}

.empty-desc {
  margin: 8px 0 0;
  max-width: 420px;
  font-size: 15px;
  line-height: 1.7;
}

.empty-actions {
  margin-top: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  font-size: 15px;
}

.empty-state.compact {
  padding: 26px 12px;
}

.empty-state.compact .empty-illustration {
  width: 64px;
  height: 64px;
  margin-bottom: 10px;
}

.empty-state.compact .empty-illustration .el-icon {
  font-size: 28px;
}

.empty-state.compact .empty-title {
  font-size: 16px;
}

.empty-state.compact .empty-desc {
  font-size: 14px;
}
</style>
