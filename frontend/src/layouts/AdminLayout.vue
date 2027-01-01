<script setup>
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const menus = [
  { name: 'admin-dashboard', path: '/admin', label: '数据概览', icon: 'DataLine' },
  { name: 'admin-users', path: '/admin/users', label: '用户管理', icon: 'User' },
  { name: 'admin-shops', path: '/admin/shops', label: '店铺管理', icon: 'Shop' },
  { name: 'admin-notes', path: '/admin/notes', label: '探店笔记', icon: 'Document' },
  { name: 'admin-comments', path: '/admin/comments', label: '评论管理', icon: 'ChatDotRound' },
  { name: 'admin-categories', path: '/admin/categories', label: '搜索筛选管理', icon: 'Menu' },
  { name: 'admin-audit-words', path: '/admin/audit-words', label: '违规词管理', icon: 'Warning' },
  { name: 'admin-applies', path: '/admin/creator-applies', label: '创作者审核', icon: 'Stamp' }
]

const contentRef = ref(null)

watch(
  () => route.path,
  () => {
    if (contentRef.value) contentRef.value.scrollTop = 0
  }
)

const active = computed(() => {
  const fromMenu = {
    comments: '/admin/comments',
    applies: '/admin/creator-applies',
    users: '/admin/users',
    notes: '/admin/notes',
    shops: '/admin/shops'
  }[route.query.from]
  if (route.name === 'admin-user-content' && fromMenu) return fromMenu
  const hit = menus.find((item) => item.path !== '/admin' && route.path.startsWith(item.path))
  return hit ? hit.path : '/admin'
})
const current = computed(() => {
  if (route.name === 'admin-user-content') return '用户内容管理'
  if (route.name === 'admin-note-edit') return '编辑探店笔记'
  return menus.find((item) => item.name === route.name)?.label || '管理后台'
})
const crumb = computed(() =>
  route.name === 'admin-user-content'
    ? '管理后台 / 用户管理 / 用户内容管理'
    : route.name === 'admin-note-edit'
      ? '管理后台 / 探店笔记 / 编辑探店笔记'
      : `管理后台 / ${current.value}`
)

function logout() {
  auth.logout()
  showSuccess('已退出登录')
  router.push('/login')
}
</script>

<template>
  <div class="admin">
    <aside class="sidebar">
      <router-link to="/admin" class="brand">
        <span class="brand-mark">探</span>
        <span>
          <strong class="display">食迹后台</strong>
          <small>ADMIN CONSOLE</small>
        </span>
      </router-link>

      <div class="menu-group-title">平台运营</div>
      <router-link
        v-for="menu in menus"
        :key="menu.name"
        :to="menu.path"
        class="menu-item"
        :class="{ active: active === menu.path }"
      >
        <el-icon><component :is="menu.icon" /></el-icon>
        {{ menu.label }}
      </router-link>

      <div class="sidebar-foot">
        <router-link to="/" class="back-site">
          <el-icon><Back /></el-icon>
          返回前台
        </router-link>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div>
          <div class="crumb">{{ crumb }}</div>
          <h1>{{ current }}</h1>
        </div>
        <div class="account">
          <div class="user-chip">
            <img :src="auth.user?.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
            <span>{{ auth.user?.nickname || '管理员' }}</span>
          </div>
          <el-button class="logout-btn" round @click="logout">退出登录</el-button>
        </div>
      </header>

      <div ref="contentRef" class="content">
        <router-view />
      </div>
    </div>
  </div>
</template>

<style scoped>
.admin {
  height: 100vh;
  display: flex;
  background: #f6f1ea;
  overflow: hidden;
}

.sidebar {
  width: 236px;
  flex: 0 0 236px;
  background: #201510;
  color: rgba(255, 255, 255, 0.7);
  padding: 26px 16px;
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 8px 26px;
  color: #fff;
}

.brand-mark {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: var(--brand);
  display: grid;
  place-items: center;
  font-family: 'Songti SC', serif;
  font-size: 21px;
}

.brand strong {
  display: block;
  font-size: 18px;
  letter-spacing: 2px;
}

.brand small {
  font-size: 11px;
  letter-spacing: 1.4px;
  color: rgba(255, 255, 255, 0.4);
}

.menu-group-title {
  font-size: 13px;
  letter-spacing: 2px;
  color: rgba(255, 255, 255, 0.32);
  padding: 0 12px 10px;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 12px;
  border-radius: 10px;
  font-size: 16px;
  margin-bottom: 4px;
  transition: all 0.2s;
}

.menu-item:hover {
  background: rgba(255, 255, 255, 0.06);
  color: #fff;
}

.menu-item.active {
  background: var(--brand);
  color: #fff;
  box-shadow: 0 10px 20px -12px rgba(226, 85, 47, 0.9);
}

.sidebar-foot {
  margin-top: auto;
  padding: 16px 12px 4px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.back-site {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 42px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.18);
  color: #fff;
  font-size: 15px;
  letter-spacing: 1px;
  transition: all 0.2s;
}

.back-site:hover {
  background: var(--brand);
  border-color: var(--brand);
}

.main {
  flex: 1;
  min-width: 0;
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.topbar {
  flex: 0 0 82px;
  height: 82px;
  padding: 0 30px;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  position: sticky;
  top: 0;
  z-index: 20;
}

.crumb {
  font-size: 13px;
  color: var(--muted);
  letter-spacing: 1px;
}

.topbar h1 {
  margin: 2px 0 0;
  font-size: 20px;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 5px 12px 5px 5px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid var(--line);
  font-size: 15px;
}

.user-chip img {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
}

.account {
  display: flex;
  align-items: center;
  gap: 10px;
}

.logout-btn {
  height: 38px;
  padding: 0 18px;
  font-size: 15px;
}

.content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overflow-anchor: none;
  scrollbar-gutter: stable;
  padding: 26px 30px 50px;
}
:deep(.el-table th.el-table__cell:last-child .cell) {
  padding-left: 18px;
}

.content :deep(.el-input__wrapper),
.content :deep(.el-select__wrapper) {
  height: 36px;
  border-radius: 10px;
}

.content :deep(.toolbar) {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.content :deep(.toolbar > .el-input),
.content :deep(.toolbar > .el-select),
.content :deep(.toolbar > .el-button),
.content :deep(.toolbar > .el-radio-group) {
  flex: 0 0 auto;
}

  .content :deep(.toolbar .el-button) {
    height: 36px;
    border-radius: 10px;
    padding: 0 18px;
  }

  /* 工具栏按钮之间只保留 gap，去掉 Element 默认的 12px 相邻外边距 */
  .content :deep(.toolbar .el-button + .el-button) {
    margin-left: 0;
  }

.content :deep(.toolbar .el-radio-button__inner) {
  height: 36px;
  display: flex;
  align-items: center;
  padding: 0 16px;
}
</style>
