<script setup>
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { computed, ref } from 'vue'

import { fileApi } from '@/api'

const props = defineProps({
  modelValue: { type: [String, Array], default: '' },
  limit: { type: Number, default: 1 },
  accept: { type: String, default: 'image/*' },
  tip: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue'])

const uploading = ref(false)
const inputRef = ref()

const urls = computed(() => {
  if (Array.isArray(props.modelValue)) return props.modelValue.filter(Boolean)
  return props.modelValue ? [props.modelValue] : []
})

function pick() {
  inputRef.value?.click()
}

async function onChange(event) {
  const files = Array.from(event.target.files || [])
  event.target.value = ''
  if (!files.length) return
  if (urls.value.length + files.length > props.limit) {
    showWarning(`最多上传 ${props.limit} 个文件`)
    return
  }
  uploading.value = true
  try {
    const uploaded = []
    for (const file of files) {
      const data = await fileApi.upload(file)
      uploaded.push(data.url)
    }
    if (Array.isArray(props.modelValue) || props.limit > 1) {
      emit('update:modelValue', [...urls.value, ...uploaded].slice(0, props.limit))
    } else {
      emit('update:modelValue', uploaded[0])
    }
  } finally {
    uploading.value = false
  }
}

function remove(index) {
  if (Array.isArray(props.modelValue)) {
    emit('update:modelValue', urls.value.filter((_, i) => i !== index))
  } else {
    emit('update:modelValue', '')
  }
}
</script>

<template>
  <div class="image-upload">
    <div class="thumbs">
      <div v-for="(url, index) in urls" :key="url + index" class="thumb">
        <img :src="url" alt="upload" />
        <button type="button" class="remove" @click="remove(index)">×</button>
      </div>
      <button v-if="urls.length < limit" type="button" class="add" :disabled="uploading" @click="pick">
        <span v-if="uploading">上传中…</span>
        <template v-else>
          <span class="plus">+</span>
          <span class="hint">{{ tip || '上传' }}</span>
        </template>
      </button>
    </div>
    <input ref="inputRef" type="file" :accept="accept" :multiple="limit > 1" hidden @change="onChange" />
  </div>
</template>

<style scoped>
.thumbs {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.thumb,
.add {
  width: 96px;
  height: 96px;
  border-radius: 10px;
  overflow: hidden;
  position: relative;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.remove {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 22px;
  height: 22px;
  border: none;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  cursor: pointer;
  line-height: 1;
}

.add {
  border: 1px dashed var(--line-strong, #d9c7b8);
  background: #fdf9f5;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  cursor: pointer;
  color: var(--muted, #8a7466);
}

.add .plus {
  font-size: 22px;
  line-height: 1;
}

.add .hint {
  font-size: 14px;
}
</style>