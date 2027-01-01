<template>
  <el-dialog
    v-model="visible"
    title="权限变更提醒"
    width="460px"
    align-center
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    :show-close="false"
  >
    <div v-if="notice" class="role-notice">
      <div class="role-flow">
        <span>{{ roleName(notice.oldRole) }}</span>
        <span class="role-arrow">→</span>
        <span class="role-new">{{ roleName(notice.newRole) }}</span>
      </div>
      <p v-if="notice.type === 1" class="notice-main">
        恭喜，你的账号已升级为探店创作者，现在可以发布探店笔记和短视频了。
      </p>
      <template v-else>
        <p class="notice-main">你的探店创作者权限已被收回，当前身份为美食爱好者。</p>
        <div class="notice-reason">
          <span>降级原因</span>
          <p>{{ notice.reason || '平台调整' }}</p>
        </div>
      </template>
      <p class="notice-tip">如有疑问，可联系平台管理员。</p>
    </div>
    <template #footer>
      <el-button type="primary" @click="close">我已知晓</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { userApi } from '@/api'

const auth = useAuthStore()
const visible = ref(false)
const notice = ref(null)

const roleNames = { USER: '美食爱好者', CREATOR: '探店创作者', ADMIN: '平台管理员' }
function roleName(role) {
  return roleNames[role] || role
}

watch(
  () => auth.roleNotice,
  (value) => {
    if (value) {
      notice.value = value
      visible.value = true
    }
  },
  { immediate: true }
)

async function close() {
  try {
    await userApi.ackRoleNotice()
  } finally {
    visible.value = false
    notice.value = null
    auth.roleNotice = null
  }
}
</script>

<style scoped>
.role-notice {
  font-size: 16px;
  color: var(--ink-2);
}
.role-flow {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 18px;
  border-radius: 12px;
  background: #fff6f0;
  color: var(--muted);
}
.role-arrow {
  color: var(--brand);
  font-size: 18px;
}
.role-new {
  color: var(--brand);
  font-weight: 600;
}
.notice-main {
  margin: 18px 0 0;
  line-height: 1.8;
}
.notice-reason {
  margin-top: 14px;
  padding: 12px 16px;
  border-radius: 10px;
  background: #fdf6f2;
  border: 1px solid #f3d9cb;
}
.notice-reason span {
  font-size: 14px;
  color: var(--muted);
}
.notice-reason p {
  margin: 6px 0 0;
  color: var(--ink);
  line-height: 1.7;
}
.notice-tip {
  margin: 16px 0 0;
  font-size: 14px;
  color: var(--muted);
}
</style>
