import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { createRouter, createWebHistory } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const routes = [
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    children: [
      { path: '', name: 'home', component: () => import('@/views/HomeView.vue') },
      { path: 'shops', name: 'shops', component: () => import('@/views/ShopListView.vue') },
      { path: 'shops/:id', name: 'shop-detail', component: () => import('@/views/ShopDetailView.vue') },
      { path: 'notes', name: 'notes', component: () => import('@/views/NoteListView.vue') },
      { path: 'notes/:id', name: 'note-detail', component: () => import('@/views/NoteDetailView.vue') },
      { path: 'search', name: 'search', component: () => import('@/views/SearchView.vue') },
      { path: 'users/:id', name: 'user-home', component: () => import('@/views/UserHomeView.vue') },
      { path: 'me', name: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { auth: true, hideFooter: true } },
      { path: 'creator', name: 'creator', component: () => import('@/views/CreatorApplyView.vue'), meta: { auth: true, hideFooter: true } },
  {
    path: 'notes/new',
    name: 'note-create',
    component: () => import('@/views/NoteEditorView.vue'),
    meta: { auth: true, creator: true }
  },
      {
        path: 'notes/:id/edit',
        name: 'note-edit',
        component: () => import('@/views/NoteEditorView.vue'),
        meta: { auth: true }
      }
    ]
  },
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
  { path: '/register', name: 'register', component: () => import('@/views/RegisterView.vue') },
  {
    path: '/register/creator',
    name: 'register-creator',
    component: () => import('@/views/CreatorRegisterView.vue')
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { auth: true, admin: true },
    children: [
      { path: '', alias: 'dashboard', name: 'admin-dashboard', component: () => import('@/views/admin/DashboardView.vue') },
    { path: 'users', name: 'admin-users', component: () => import('@/views/admin/UsersView.vue') },
    {
      path: 'users/:id/content',
      name: 'admin-user-content',
      component: () => import('@/views/admin/UserContentView.vue'),
      meta: { title: '用户内容管理' }
    },
      { path: 'shops', name: 'admin-shops', component: () => import('@/views/admin/ShopsView.vue') },
    { path: 'audit', redirect: { path: '/admin/notes', query: { status: '0' } } },
    { path: 'notes', name: 'admin-notes', component: () => import('@/views/admin/NotesView.vue') },
    {
      path: 'notes/:id/edit',
      name: 'admin-note-edit',
      component: () => import('@/views/admin/NoteEditView.vue'),
      meta: { title: '编辑探店笔记' }
    },
    { path: 'shop-notes', redirect: '/admin/shops' },
      { path: 'comments', name: 'admin-comments', component: () => import('@/views/admin/CommentsView.vue') },
      { path: 'creator-applies', name: 'admin-applies', component: () => import('@/views/admin/CreatorAppliesView.vue') },
      { path: 'categories', name: 'admin-categories', component: () => import('@/views/admin/CategoriesView.vue') },
      { path: 'audit-words', name: 'admin-audit-words', component: () => import('@/views/admin/AuditWordsView.vue') }
    ]
  },
  { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFoundView.vue') }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  // 同一页面内只改 query（如个人中心的菜单切换、列表筛选、翻页）时保持滚动位置，
  // 避免内容更新时整页被"回弹"到顶部；真正换页面才回到顶部。
  scrollBehavior: (to, from, savedPosition) => {
    if (savedPosition) return savedPosition
    if (to.path === from.path) return false
    return { top: 0 }
  }
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.meta.auth && !auth.isLogin) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.admin) {
    if (!auth.user) {
      try {
        await auth.fetchMe()
      } catch {
        return { name: 'login', query: { redirect: to.fullPath } }
      }
    }
    if (!auth.isAdmin) {
      showError('该页面仅平台管理员可访问')
      return { name: 'home' }
    }
  }
  if (to.meta.creator && !auth.canCreateNote) {
    showError('发布探店内容需先申请成为探店创作者')
    return { name: 'creator' }
  }
  return true
})

export default router

// 首屏空闲时预加载其余路由组件：切换页面时不再等待按需加载的 chunk，避免白屏闪烁
const lazyLoaders = []
const collectLazy = (list = []) => {
  list.forEach((route) => {
    if (typeof route.component === 'function') lazyLoaders.push(route.component)
    if (route.children) collectLazy(route.children)
  })
}
collectLazy(routes)

export function prefetchRoutes() {
  const idle =
    window.requestIdleCallback || ((fn) => window.setTimeout(fn, 300))
  idle(() => {
    lazyLoaders.forEach((load) => {
      try {
        load()
      } catch (error) {
        /* 预加载失败不影响正常访问 */
      }
    })
  })
}
