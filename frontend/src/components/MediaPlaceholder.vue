<script setup>
defineProps({
  text: { type: String, default: '暂未上传实图' },
  compact: { type: Boolean, default: false }
})
</script>

<template>
  <div class="media-placeholder" :class="{ compact }">
    <el-icon><Picture /></el-icon>
    <span>{{ text }}</span>
  </div>
</template>

<style scoped>
.media-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  height: 100%;
  min-height: 48px;
  padding: 6px;
  box-sizing: border-box;
  border: 1px dashed #e3d3c4;
  border-radius: 10px;
  background: #faf6f1;
  color: #a08d7d;
  font-size: 13px;
  line-height: 1.3;
  text-align: center;
}

.media-placeholder .el-icon {
  font-size: 22px;
  color: #c4b0a0;
}

.media-placeholder.compact {
  gap: 2px;
  padding: 2px;
}

.media-placeholder.compact .el-icon {
  font-size: 16px;
}

.media-placeholder.compact span {
  font-size: 10px;
  line-height: 1.2;
}
</style>
