<script setup>
import { ref, watch } from 'vue'
import { showWarning } from '@/utils/message'
import { guardEnter } from '@/utils/textarea'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, default: '驳回' },
  tip: { type: String, default: '' },
  defaultReason: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue', 'confirm'])

const reason = ref('')

watch(
  () => props.modelValue,
  (open) => {
    if (open) reason.value = props.defaultReason
  }
)

function close() {
  emit('update:modelValue', false)
}

function confirm() {
  const value = reason.value.trim()
    if (!value) return showWarning('请填写驳回原因')
  emit('confirm', value)
  close()
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    :title="title"
    width="440px"
    append-to-body
    @update:model-value="emit('update:modelValue', $event)"
  >
    <p v-if="tip" class="reject-tip">{{ tip }}</p>
    <el-input
      v-model="reason"
      type="textarea"
      :autosize="{ minRows: 3, maxRows: 6 }"
      resize="none"
      maxlength="200"
      show-word-limit
      @keydown="guardEnter"
    />
    <template #footer>
      <el-button @click="close">取消</el-button>
      <el-button type="danger" @click="confirm">确认驳回</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.reject-tip {
  margin: 0 0 12px;
  color: var(--text-2, #7a6a5f);
  font-size: 14px;
  line-height: 1.6;
}
</style>
