<template>
  <span v-if="author" class="role-tag role-author" :class="sizeClass">作者</span>
  <el-tooltip v-else-if="role" :content="hint" placement="top" :show-after="250">
    <span class="role-tag" :class="[roleClass, sizeClass]">
      <SealIcon v-if="role === 'CREATOR'" class="seal" :size="size === 'sm' ? 11 : 13" />
      {{ label }}
    </span>
  </el-tooltip>
</template>

<script setup>
import { computed } from 'vue'
import SealIcon from '@/components/SealIcon.vue'

const props = defineProps({
  role: { type: String, default: '' },
  size: { type: String, default: 'md' },
  short: { type: Boolean, default: false },
  author: { type: Boolean, default: false }
})

const roleClass = computed(() => `role-${(props.role || 'USER').toLowerCase()}`)
const sizeClass = computed(() => (props.size === 'sm' ? 'sm' : ''))

const label = computed(() => {
  if (props.role === 'CREATOR') return props.short ? '认证' : '探店创作者'
  if (props.role === 'ADMIN') return props.short ? '管理员' : '平台管理员'
  return props.short ? '食客' : '美食爱好者'
})

const hint = computed(() => {
  if (props.role === 'CREATOR') return '已通过平台认证的探店创作者，内容经过资质审核'
  if (props.role === 'ADMIN') return '平台管理员，负责内容审核与运营'
    return '美食爱好者，可发布探店笔记与评论'
})
</script>

<style scoped>
.role-tag {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 1px 7px;
  border-radius: 999px;
  font-size: 12px;
  line-height: 17px;
  white-space: nowrap;
}

.role-tag.role-creator {
  background: linear-gradient(135deg, #fff7dd, #f7dd9f);
  border: 1px solid rgba(196, 146, 52, 0.45);
  color: #8a5a0c;
  font-weight: 600;
}

.role-tag.role-creator .seal {
  color: #b07c1d;
}

.role-tag.role-user {
  background: rgba(226, 85, 47, 0.08);
  border: 1px solid rgba(226, 85, 47, 0.18);
  color: #c25a33;
}

.role-tag.role-admin {
  background: #3b2a1d;
  border: 1px solid #3b2a1d;
  color: #f7e6c8;
}

.role-tag.role-author {
  background: #f3e7d7;
  border: 1px solid #e6d5bf;
  color: #8a5a2b;
  font-weight: 600;
}

.role-tag.sm {
  padding: 0 6px;
  font-size: 11px;
  line-height: 15px;
}
</style>
