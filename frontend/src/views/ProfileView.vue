<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { commentApi, fileApi, noteApi, shopApi, userApi } from '@/api'
import { action, showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { useAuthStore } from '@/stores/auth'
import ShopCard from '@/components/ShopCard.vue'
import NoteCard from '@/components/NoteCard.vue'
import RoleTag from '@/components/RoleTag.vue'
import { guardEnter } from '@/utils/textarea'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const canEditNotes = computed(() => ['CREATOR', 'ADMIN'].includes(auth.user?.role))

const user = ref(auth.user || null)
const tab = ref(route.query.tab || 'notes')
const page = ref(1)
const loading = ref(true)
const lists = reactive({ notes: [], shops: [], favorites: [], likes: [], comments: [] })
const totals = reactive({ notes: 0, shops: 0, favorites: 0, likes: 0, comments: 0 })
// 个人页内容区固定两列三行（2 × 3），菜单栏下方自然留白
const sizes = reactive({ notes: 6, shops: 6, favorites: 6, likes: 6, comments: 10 })

const sideRef = ref(null)
const mainRef = ref(null)
const bodyRef = ref(null)
// 列表页内容区最小高度：取该标签页已出现过的最大高度，
// 避免翻到最后一页（条目少）时整块内容变矮、页面被浏览器回弹到顶部
const bodyMinH = ref(0)
const LIST_TABS = ['notes', 'shops', 'favorites', 'likes', 'comments']
// 各标签页数据的新鲜度，避免切回已预取的标签页时再闪一次 loading
const loadedAt = reactive({ notes: 0, shops: 0, favorites: 0, likes: 0, comments: 0 })

function syncBodyMinHeight() {
  nextTick(() => {
    const el = bodyRef.value
    if (!el) return
    if (!LIST_TABS.includes(tab.value)) {
      bodyMinH.value = 0
      return
    }
    const h = el.scrollHeight
    if (h > bodyMinH.value) bodyMinH.value = h
  })
}

const rawList = computed(() => {
  if (tab.value === 'notes') return lists.notes
  if (tab.value === 'shops') return lists.shops
  if (tab.value === 'favorites') return lists.favorites
  if (tab.value === 'likes') return lists.likes
  if (tab.value === 'comments') return lists.comments
  return []
})

const pageSize = computed(() => sizes[tab.value] || 6)

const pageCount = computed(() => Math.max(1, Math.ceil(rawList.value.length / pageSize.value)))

const paged = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return rawList.value.slice(start, start + pageSize.value)
})

function fitCards() {
  if (page.value > pageCount.value) page.value = pageCount.value
}

let observer

function syncHeight() {
  if (mainRef.value) mainRef.value.style.height = ''
  bodyMinH.value = 0
  fitCards()
  syncBodyMinHeight()
}

const profile = reactive({ nickname: '', bio: '', phone: '', email: '', avatar: '' })
const saving = ref(false)
const passwordSaving = ref(false)
const passwordForm = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const menus = computed(() => [
  { group: '我的内容', items: [
    { key: 'notes', label: '我的笔记', icon: 'Notebook', count: totals.notes },
    { key: 'shops', label: '收藏店铺', icon: 'Shop', count: totals.shops },
    { key: 'favorites', label: '收藏笔记', icon: 'Star', count: totals.favorites },
    { key: 'likes', label: '点赞笔记', icon: 'StarFilled', count: totals.likes },
    { key: 'comments', label: '我的评论', icon: 'ChatDotRound', count: totals.comments }
  ] },
  { group: '账号设置', items: [
    ...(user.value?.role === 'USER' ? [{ key: 'creator', label: '创作者认证', icon: 'Medal' }] : []),
    { key: 'profile', label: '个人资料', icon: 'User' },
    { key: 'password', label: '修改密码', icon: 'Lock' },
    ...(auth.isAdmin ? [{ key: 'admin', label: '后台管理', icon: 'Setting' }] : [])
  ] }
])

const currentTitle = computed(() => {
  const map = {
    notes: '我的笔记',
    shops: '收藏店铺',
    favorites: '收藏笔记',
    likes: '点赞笔记',
    comments: '我的评论',
    profile: '个人资料',
    password: '修改密码'
  }
  return map[tab.value] || '我的笔记'
})

const currentCount = computed(() => {
  const map = {
    notes: totals.notes,
    shops: totals.shops,
    favorites: totals.favorites,
    likes: totals.likes,
    comments: totals.comments
  }
  return map[tab.value] ?? null
})

function commentLink(comment) {
  const base = comment.targetType === 1 ? `/shops/${comment.targetId}` : `/notes/${comment.targetId}`
  return `${base}#comment-${comment.id}`
}

async function loadUser() {
  user.value = await userApi.me()
  totals.notes = user.value.noteCount || 0
  totals.shops = user.value.favoriteShopCount || 0
  totals.favorites = user.value.favoriteNoteCount || 0
  totals.comments = user.value.commentCount || 0
  try {
    const liked = await userApi.likedNotes({ page: 1, size: 1 })
    totals.likes = liked.total || 0
  } catch (e) {
    totals.likes = 0
  }
  Object.assign(profile, {
    nickname: user.value.nickname,
    bio: user.value.bio || '',
    phone: user.value.phone || '',
    email: user.value.email || '',
    avatar: user.value.avatar || ''
  })
}

async function fetchTab(key) {
  if (key === 'notes') {
    const data = await userApi.myNotes({ page: 1, size: 100 })
    lists.notes = data.records
    totals.notes = data.total
  } else if (key === 'shops') {
    const data = await userApi.favoriteShops({ page: 1, size: 100 })
    lists.shops = data.records
    totals.shops = data.total
  } else if (key === 'favorites') {
    const data = await userApi.favoriteNotes({ page: 1, size: 100 })
    lists.favorites = data.records
    totals.favorites = data.total
  } else if (key === 'likes') {
    const data = await userApi.likedNotes({ page: 1, size: 100 })
    lists.likes = data.records
    totals.likes = data.total
  } else if (key === 'comments') {
    const data = await userApi.myComments({ page: 1, size: 100 })
    lists.comments = data.records
    totals.comments = data.total
  }
  loadedAt[key] = Date.now()
}

async function loadTab(force = false) {
  if (!LIST_TABS.includes(tab.value)) return
  if (!force && loadedAt[tab.value] && Date.now() - loadedAt[tab.value] < 60 * 1000) {
    await fitCards()
    return
  }
  loading.value = true
  try {
    await fetchTab(tab.value)
    await fitCards()
  } finally {
    loading.value = false
  }
}

// 首屏就把其余标签页的数据取回，切换菜单时直接有内容，
// 不会先闪一下空白（首访某标签页时才会出现的闪烁）
async function prefetchTabs() {
  await Promise.allSettled(LIST_TABS.filter((key) => key !== tab.value).map((key) => fetchTab(key)))
}

function selectMenu(key) {
  if (key === 'creator') {
    router.push('/creator')
    return
  }
  if (key === 'admin') {
    router.push('/admin')
    return
  }
  tab.value = key
}

async function uploadAvatar(option) {
  const data = await fileApi.upload(option.file)
  profile.avatar = data.url
  showSuccess('头像已上传，保存后生效')
}

async function saveProfile() {
  if (!profile.nickname.trim()) return showWarning('昵称不能为空')
  saving.value = true
  try {
    const vo = await userApi.update({ ...profile })
    user.value = vo
    auth.user = user.value
    auth.persist()
    profile.bio = vo.bio || ''
    showSuccess('资料已更新')
  } finally {
    saving.value = false
  }
}

async function removeNote(note) {
  await ElMessageBox.confirm('确定删除这篇探店笔记吗？', '删除', { type: 'warning' })
  const { noteApi } = await import('@/api')
  await noteApi.remove(note.id)
  showSuccess('已删除')
  loadTab(true)
  loadUser()
}

// 取消收藏/点赞后卡片先留在原位，按钮变为“重新收藏/重新点赞”，刷新或离开页面后再真正归位
async function toggleShopFav(shop) {
  if (!shop.favorited) {
    shop.favorited = await shopApi.favorite(shop.id, true)
    action('已重新收藏', 'success', 'favorite')
    return
  }
  shop.favorited = await shopApi.favorite(shop.id, false)
  action('已取消收藏', 'info', 'favorite')
}

async function toggleFavNote(note) {
  if (!note.favorited) {
    note.favorited = await noteApi.favorite(note.id, true)
    action('已重新收藏', 'success', 'favorite')
    return
  }
  note.favorited = await noteApi.favorite(note.id, false)
  action('已取消收藏', 'info', 'favorite')
}

async function toggleLikedNote(note) {
  if (!note.liked) {
    note.liked = await noteApi.like(note.id, true)
    action('已重新点赞', 'success', 'like')
    return
  }
  note.liked = await noteApi.like(note.id, false)
  action('已取消点赞', 'info', 'like')
}

async function removeComment(comment) {
    await ElMessageBox.confirm('确定删除这条评论吗？', '提示', { type: 'warning' })
  await commentApi.remove(comment.id)
  lists.comments = lists.comments.filter((item) => item.id !== comment.id)
  totals.comments -= 1
  if (user.value) user.value.commentCount -= 1
  showSuccess('已删除')
}

async function changePassword() {
  if (!passwordForm.oldPassword || !passwordForm.newPassword) {
    return showWarning('请填写当前密码与新密码')
  }
  if (passwordForm.newPassword.length < 6) {
    return showWarning('新密码不少于 6 位')
  }
  if (passwordForm.newPassword !== passwordForm.confirm) {
    return showWarning('两次输入的新密码不一致')
  }
  passwordSaving.value = true
  try {
    await userApi.password({ oldPassword: passwordForm.oldPassword, newPassword: passwordForm.newPassword })
    showSuccess('密码已修改')
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirm = ''
  } finally {
    passwordSaving.value = false
  }
}

watch(tab, (value) => {
  // 列表页之间切换时保留已有的最小高度，避免首次进入某标签页时内容区先塌陷再撑开（闪烁）
  if (!LIST_TABS.includes(value)) bodyMinH.value = 0
  router.replace({ query: { ...route.query, tab: value } })
  page.value = 1
  loadTab()
  syncBodyMinHeight()
})

// 翻页或数据刷新后重新量一次，只增不减，保证最后一页内容变少时页面高度不变
watch(paged, syncBodyMinHeight)

onMounted(async () => {
  await loadUser()
  loadTab()
  prefetchTabs()
  await nextTick()
  if (sideRef.value) {
    observer = new ResizeObserver(syncHeight)
    observer.observe(sideRef.value)
    syncHeight()
  }
  window.addEventListener('resize', syncHeight)
})

onBeforeUnmount(() => {
  if (observer) observer.disconnect()
  window.removeEventListener('resize', syncHeight)
})
</script>

<template>
  <div class="page">
    <div class="container profile-wrap" v-loading="!user" element-loading-background="transparent">
      <div v-if="user" class="center-layout">
        <aside ref="sideRef" class="side-card">
          <div class="side-user">
            <img :src="user.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
            <strong>{{ user.nickname }}</strong>
            <RoleTag :role="user.role" />
          <p class="side-bio">{{ user.bio || '这个人很爱吃，还没写简介。' }}</p>
          </div>

          <nav class="side-menu">
            <template v-for="group in menus" :key="group.group">
              <p class="menu-title">{{ group.group }}</p>
              <button
                v-for="item in group.items"
                :key="item.key"
                type="button"
                class="menu-item"
                :class="{ active: item.key === tab }"
                @click="selectMenu(item.key)"
              >
                <el-icon :class="'icon-' + item.key"><component :is="item.icon" /></el-icon>
                <span>{{ item.label }}</span>
                <em v-if="item.count !== undefined">{{ item.count }}</em>
              </button>
            </template>
          </nav>
        </aside>

        <section ref="mainRef" class="main-card">
          <div class="main-head">
            <h3>{{ currentTitle }}</h3>
            <span v-if="currentCount !== null" class="muted">共 {{ currentCount }} 条</span>
            <el-button class="write-btn" type="primary" round @click="router.push('/notes/new')">
              <el-icon><EditPen /></el-icon>写笔记
            </el-button>
          </div>

            <div
              ref="bodyRef"
              class="main-body"
              v-loading="loading && !rawList.length"
              element-loading-background="transparent"
              :style="bodyMinH ? { minHeight: bodyMinH + 'px' } : undefined"
            >
            <template v-if="tab === 'notes'">
              <div v-if="rawList.length" class="note-grid">
                <div v-for="note in paged" :key="note.id" class="my-note">
                  <NoteCard :note="note" hide-react />
                  <div class="note-ops">
                    <el-tag size="small" :type="note.status === 1 ? 'success' : note.status === 0 ? 'warning' : 'danger'" effect="plain">
                      {{ note.status === 1 ? '已发布' : note.status === 0 ? '审核中' : note.status === 2 ? '未通过' : '已下架' }}
                    </el-tag>
                    <span class="muted">{{ note.viewCount }} 浏览</span>
                    <span class="ops-actions">
                      <a v-if="canEditNotes" @click="router.push(`/notes/${note.id}/edit`)">编辑</a>
                      <span v-else class="op-locked" aria-disabled="true" title="重新申请成为探店创作者后可编辑">编辑</span>
                      <a @click="removeNote(note)">删除</a>
                    </span>
                    <span v-if="note.auditRemark && note.status !== 1" class="audit-reason" :title="note.auditRemark">
                      {{ note.status === 3 ? '下架原因' : '驳回原因' }}：{{ note.auditRemark }}
                    </span>
                  </div>
                </div>
              </div>
              <div v-else-if="!loading" class="empty-box">
                <el-icon class="empty-icon"><Notebook /></el-icon>
                <span>
                  还没有发布探店笔记，
                  <router-link :to="canEditNotes ? '/notes/new' : '/creator'" style="color: var(--brand)">
                    {{ canEditNotes ? '写一篇' : '申请创作者' }}
                  </router-link>
                </span>
              </div>
            </template>

            <template v-else-if="tab === 'shops'">
              <div v-if="rawList.length" class="shop-grid">
                <div v-for="shop in paged" :key="shop.id" class="my-shop">
                  <ShopCard :shop="shop" />
                  <div class="shop-ops">
                    <el-tag size="small" :type="shop.favorited ? 'success' : 'info'" effect="plain">
                      {{ shop.favorited ? '已收藏' : '未收藏' }}
                    </el-tag>
                    <span class="muted">{{ shop.viewCount }} 浏览</span>
                    <a @click="toggleShopFav(shop)">{{ shop.favorited ? '取消收藏' : '重新收藏' }}</a>
                  </div>
                </div>
              </div>
              <div v-else-if="!loading" class="empty-box">
                <el-icon class="empty-icon"><Shop /></el-icon>
                <span>
                  还没有收藏店铺，
                  <router-link to="/" class="empty-link">去首页看看热门店铺</router-link>
                </span>
              </div>
            </template>

            <template v-else-if="tab === 'favorites'">
              <div v-if="rawList.length" class="note-grid">
                <div v-for="note in paged" :key="note.id" class="my-note">
                  <NoteCard :note="note" />
                  <div class="note-ops">
                    <el-tag size="small" :type="note.favorited ? 'success' : 'info'" effect="plain">
                      {{ note.favorited ? '已收藏' : '未收藏' }}
                    </el-tag>
                    <span class="muted">{{ note.viewCount }} 浏览 · {{ note.likeCount }} 赞</span>
                    <a @click="toggleFavNote(note)">{{ note.favorited ? '取消收藏' : '重新收藏' }}</a>
                  </div>
                </div>
              </div>
              <div v-else-if="!loading" class="empty-box">
                <el-icon class="empty-icon"><Star /></el-icon>
                <span>
                  还没有收藏笔记，
                  <router-link to="/notes" class="empty-link">去探店笔记逛逛</router-link>
                </span>
              </div>
            </template>

            <template v-else-if="tab === 'likes'">
              <div v-if="rawList.length" class="note-grid">
                <div v-for="note in paged" :key="note.id" class="my-note">
                  <NoteCard :note="note" />
                  <div class="note-ops">
                    <el-tag size="small" :type="note.liked ? 'warning' : 'info'" effect="plain">
                      {{ note.liked ? '已点赞' : '未点赞' }}
                    </el-tag>
                    <span class="muted">{{ note.viewCount }} 浏览 · {{ note.likeCount }} 赞</span>
                    <a @click="toggleLikedNote(note)">{{ note.liked ? '取消点赞' : '重新点赞' }}</a>
                  </div>
                </div>
              </div>
              <div v-else-if="!loading" class="empty-box">
                <el-icon class="empty-icon"><StarFilled /></el-icon>
                <span>
                  还没有点赞过笔记，
                  <router-link to="/notes" class="empty-link">去发现值得点赞的探店</router-link>
                </span>
              </div>
            </template>

            <template v-else-if="tab === 'comments'">
              <div v-if="rawList.length" class="comments-list">
                <div v-for="comment in paged" :key="comment.id" class="comment-row">
                  <router-link class="comment-body" :to="commentLink(comment)">
                    <div class="muted comment-meta" style="font-size: 16px">
                      <span class="comment-meta-text">
                        评论了{{ comment.targetType === 1 ? '店铺' : '笔记' }}「{{ comment.targetName || '—' }}」
                        · {{ comment.createTime }}
                      </span>
                      <span class="comment-rate">
                        <el-rate v-if="comment.rating" :model-value="comment.rating" disabled size="small" />
                      </span>
                    </div>
                    <div class="comment-content-line">
                      <p>{{ comment.content }}</p>
                    </div>
                  </router-link>
                  <div class="comment-foot">
                    <el-tag
                      v-if="comment.status !== 1"
                      class="comment-status"
                      size="small"
                      :type="comment.status === 2 ? 'danger' : 'warning'"
                      effect="plain"
                    >
                      {{ comment.status === 2 ? '未通过' : '审核中' }}
                    </el-tag>
                    <p v-if="comment.status === 2 && comment.auditRemark" class="audit-reason comment-reason">
                      驳回原因：{{ comment.auditRemark }}
                    </p>
                    <el-button text type="danger" class="comment-del" @click="removeComment(comment)">删除</el-button>
                  </div>
                </div>
              </div>
              <div v-else-if="!loading" class="empty-box">
                <el-icon class="empty-icon"><ChatDotRound /></el-icon>
                <span>
              还没有发表过评论，
                  <router-link to="/" class="empty-link">去首页逛逛</router-link>
                </span>
              </div>
            </template>

            <template v-else-if="tab === 'profile'">
              <div class="inline-form">
                <div class="avatar-edit">
                  <img :src="profile.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
                  <div>
                    <el-upload :show-file-list="false" :http-request="uploadAvatar" accept="image/*">
                      <el-button size="small" round>更换头像</el-button>
                    </el-upload>
                    <p class="muted hint">支持 jpg / png / svg，建议方形图片</p>
                  </div>
                </div>
                <el-form label-position="top">
                  <div class="form-grid">
                    <el-form-item label="昵称">
                      <el-input v-model="profile.nickname" maxlength="20" />
                    </el-form-item>
                    <el-form-item label="手机号">
                      <el-input v-model="profile.phone" />
                    </el-form-item>
                  </div>
                  <el-form-item label="邮箱">
                    <el-input v-model="profile.email" />
                  </el-form-item>
                  <el-form-item label="个人简介">
          <el-input
            v-model="profile.bio"
            type="textarea"
            :autosize="{ minRows: 4 }"
            resize="none"
            maxlength="200"
            show-word-limit
            @keydown="guardEnter"
          />
                  </el-form-item>
                </el-form>
                <div class="form-actions">
                  <el-button type="primary" round :loading="saving" @click="saveProfile">保存资料</el-button>
                </div>
              </div>
            </template>

            <template v-else-if="tab === 'password'">
              <div class="inline-form narrow">
                <el-form label-position="top">
                  <el-form-item label="当前密码">
                    <el-input v-model="passwordForm.oldPassword" type="password" show-password />
                  </el-form-item>
                  <el-form-item label="新密码">
                    <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="不少于 6 位" />
                  </el-form-item>
                  <el-form-item label="确认新密码">
                    <el-input v-model="passwordForm.confirm" type="password" show-password />
                  </el-form-item>
                </el-form>
                <div class="form-actions">
                  <el-button type="primary" round :loading="passwordSaving" @click="changePassword">确认修改</el-button>
                </div>
              </div>
            </template>

          </div>

          <div v-if="pageCount > 1" class="pager">
            <el-pagination
              v-model:current-page="page"
              :page-size="pageSize"
              :total="rawList.length"
              layout="prev, pager, next"
              background
              small
            />
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  flex: 1 1 auto;
}

.profile-wrap {
  display: flex;
  flex-direction: column;
  flex: 1 1 auto;
}

.center-layout {
  display: flex;
  align-items: stretch;
  gap: 18px;
  flex: 1 1 auto;
}

.main-body {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  /* 顶部预留悬停上浮动效的空间，避免被 overflow 裁掉 */
  padding-top: 8px;
  margin-top: -8px;
}

.pager {
  display: flex;
  justify-content: center;
  padding: 10px 0 2px;
}

.side-card {
  flex: 0 0 216px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  padding: 14px 14px 10px;
  box-shadow: var(--shadow);
}

.side-user {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  width: 100%;
  aspect-ratio: 3 / 4;
  padding-bottom: 10px;
  border-bottom: 1px dashed var(--line);
}

.side-user img {
  width: 84px;
  height: 84px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid #fff;
  box-shadow: 0 8px 20px -14px rgba(90, 48, 24, 0.9);
}

.side-user strong {
  margin-top: 14px;
  font-size: 20px;
}

.role-tag {
  margin-top: 7px;
  padding: 0 12px;
  border: 1px solid transparent;
  border-radius: 999px;
  background: #f4ece5;
  color: var(--muted);
  font-size: 13px;
  line-height: 22px;
}

/* 认证创作者：淡金色，与笔记卡片的认证标识统一 */
.role-tag.role-creator {
  background: linear-gradient(135deg, #fff8e8, #ffedc9);
  border-color: rgba(196, 146, 52, 0.42);
  color: #92600a;
}

/* 普通用户：美食爱好者，暖陶色比灰色更有食欲 */
.role-tag.role-user {
  background: rgba(226, 85, 47, 0.08);
  border-color: rgba(226, 85, 47, 0.18);
  color: #b8532f;
}

.role-tag.role-admin {
  background: #2b1d14;
  border-color: #3d2a1d;
  color: #f3e2c7;
}

.side-bio {
  margin: 14px 0 0;
  color: var(--muted);
  font-size: 16px;
  line-height: 1.6;
  text-align: left;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.side-menu {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-top: 6px;
}

.menu-title {
  margin: 12px 10px 4px;
  color: #b9a79a;
  font-size: 13px;
  letter-spacing: 1.5px;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 10px;
  border: none;
  border-radius: 9px;
  background: none;
  color: var(--ink-2);
  font-size: 16px;
  font-family: inherit;
  text-align: left;
  cursor: pointer;
  transition: all 0.18s;
}

.menu-item .el-icon {
  font-size: 18px;
  color: #a8978a;
  width: 20px;
  height: 20px;
  flex: none;
}

/* 星形图标的笔画视觉上偏小，放大 1px 与其他菜单图标等大 */
.menu-item .el-icon.icon-favorites,
.menu-item .el-icon.icon-likes {
  font-size: 19px;
}

.menu-item em {
  margin-left: auto;
  font-style: normal;
  color: var(--muted);
  font-size: 14px;
}

.menu-item:hover {
  background: #fbf1e8;
  color: var(--brand);
}

.menu-item:hover .el-icon {
  color: var(--brand);
}

.menu-item.active {
  background: #fdeee6;
  color: var(--brand);
}

.menu-item.active .el-icon {
  color: var(--brand);
}

.main-card {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  padding: 10px 22px 12px;
  box-shadow: var(--shadow);
}

.main-card > .main-head,
.main-card > .pager {
  flex: 0 0 auto;
}

.main-card > .main-body {
  flex: 1 1 auto;
  min-height: 0;
}

.main-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 10px;
  margin-bottom: 12px;
  border-bottom: 1px solid var(--line);
}

.main-head h3 {
  margin: 0;
  font-size: 18px;
}

.main-head .muted {
  font-size: 16px;
}

.main-head .el-button {
  margin-left: auto;
}

.main-head .write-btn {
  height: 42px;
  padding: 0 22px;
  font-size: 16px;
  font-weight: 600;
  gap: 4px;
}

.shop-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.main-card :deep(.note-grid) > * {
  width: calc((100% - 36px) / 3);
}

@media (max-width: 1000px) {
  .main-card :deep(.note-grid) > * {
    width: calc((100% - 18px) / 2);
  }
}

.my-note,
.my-shop {
  min-width: 0;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  transition: transform 0.25s;
}

.my-note:hover,
.my-shop:hover {
  transform: translateY(-5px);
}

.my-note :deep(.note-card),
.my-shop :deep(.shop-card) {
  display: block;
  border-radius: var(--radius) var(--radius) 0 0;
  border-bottom: none;
  box-shadow: none;
}

.my-note :deep(.note-card):hover,
.my-shop :deep(.shop-card):hover {
  transform: none;
}

.main-card :deep(.note-card .body),
.main-card :deep(.shop-card .body) {
  min-height: 137px;
}

.note-ops,
.shop-ops {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding: 8px 12px;
  background: #fff;
  border: 1px solid var(--line);
  border-top: 1px dashed var(--line);
  border-radius: 0 0 var(--radius) var(--radius);
  font-size: 14px;
  white-space: nowrap;
  overflow: hidden;
}

.shop-ops a {
  flex: none;
  color: var(--brand);
  cursor: pointer;
  margin-left: auto;
}

.note-ops .ops-actions {
  flex: none;
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.note-ops a {
  flex: none;
  color: var(--brand);
  cursor: pointer;
}

/* 收藏/点赞页的“取消收藏/取消点赞”与编辑按钮一样靠右 */
.note-ops > a {
  margin-left: auto;
}

.note-ops .op-locked {
  flex: none;
  color: var(--muted);
  cursor: default;
  user-select: none;
}

/* 标签切换状态时只改颜色，禁止 Element 的 all 过渡把宽度拉伸 */
.note-ops :deep(.el-tag),
.shop-ops :deep(.el-tag) {
  flex: none;
  transition: none;
}

.audit-reason {
  flex: 1 0 100%;
  min-width: 0;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  white-space: normal;
  line-height: 1.5;
  color: #c0392b;
}

.comment-reason {
  margin: 4px 0 0;
  white-space: pre-wrap;
  line-height: 1.7;
  font-size: 14px;
}

@media (max-width: 1180px) {
  .note-ops .muted,
  .shop-ops .muted {
    display: none;
  }
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* 空状态：与“我的笔记”标题下的实线同宽，铺满内容区高度，仅留图标与提示 */
.main-body:has(> .empty-box) {
  padding-top: 0;
  margin-top: 0;
  display: flex;
}

.empty-box {
  flex: 1;
  width: 100%;
  min-height: 0;
  margin: 0;
  padding: 24px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  gap: 14px;
  text-align: center;
  color: var(--muted);
  background: transparent;
  border: none;
  border-radius: 0;
}

.empty-icon {
  font-size: 52px;
  color: #e2d3c5;
}

.empty-link {
  color: var(--brand);
}

.empty-link:hover {
  text-decoration: underline;
}

.inline-form {
  max-width: 620px;
  padding-top: 6px;
}

.inline-form.narrow {
  max-width: 420px;
}

.inline-form .avatar-edit {
  margin-bottom: 22px;
}

.inline-form .hint {
  margin: 6px 0 0;
  font-size: 16px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 16px;
}

.form-actions {
  margin-top: 18px;
}

.comment-row {
  display: block;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 14px 18px;
}

.comment-row p {
  margin: 8px 0 4px;
  line-height: 1.7;
}

/* “未通过/审核中”标签、驳回原因与“删除”放在同一行 */
.comment-content-line {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.comment-content-line p {
  flex: 1;
  min-width: 0;
}

.comment-status {
  flex: none;
  margin: 0;
}

.comment-foot {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 6px;
}

.comment-foot .comment-reason {
  flex: 1;
  min-width: 0;
  margin: 0;
}

.comment-del {
  flex: none;
  margin-left: auto;
}

/* 评分放在元信息行内：有无评分都不改变行高，翻页时列表高度不变 */
.comment-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 24px;
}

.comment-meta-text {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.comment-rate {
  display: flex;
  align-items: center;
  height: 20px;
  flex: none;
}

.comment-rate :deep(.el-rate) {
  display: flex;
  align-items: center;
  height: 20px;
}

.comment-rate :deep(.el-rate__item) {
  line-height: 1;
}

.comment-rate :deep(.el-rate__icon) {
  font-size: 16px;
  margin-right: 2px;
}

.comment-body {
  flex: 1;
  min-width: 0;
  display: block;
  border-radius: 10px;
}

.avatar-edit {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.avatar-edit img {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  object-fit: cover;
}

/* 浏览器缩放（≈125%-150%）时仍保持左侧菜单 + 右侧内容的布局，不提前堆叠 */
@media (max-width: 700px) {
  .page {
    display: block;
  }

  .center-layout {
    flex-direction: column;
    flex: initial;
  }

  .side-card {
    flex: none;
    width: 100%;
    padding: 16px;
  }

  .side-user {
    flex-direction: row;
    align-items: center;
    gap: 12px;
    text-align: left;
    flex-wrap: wrap;
    aspect-ratio: auto;
    padding: 4px 0 10px;
  }

  .main-body {
    overflow: visible;
  }

  .side-user img {
    width: 52px;
    height: 52px;
  }

  .side-user strong {
    margin: 0;
  }

  .side-bio {
    width: 100%;
  }

  .side-menu {
    flex-direction: row;
    flex-wrap: wrap;
  }

  .menu-title {
    display: none;
  }

  .shop-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .shop-grid {
    grid-template-columns: 1fr;
  }
}
</style>
