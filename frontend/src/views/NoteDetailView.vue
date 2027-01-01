<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import MediaPlaceholder from '@/components/MediaPlaceholder.vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { commentApi, noteApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import ThumbIcon from '@/components/ThumbIcon.vue'
import RoleTag from '@/components/RoleTag.vue'
import FavoriteIcon from '@/components/FavoriteIcon.vue'
import { action, showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { copyText, recordShare, targetUrl } from '@/utils/share'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const note = ref(null)
const comments = ref([])
const commentTotal = ref(0)
const commentPage = ref(1)
const commentSort = ref('desc')
const contentText = ref('')
const draft = ref('')
const replyTo = ref(null)
const replyTarget = ref(null)
const replyDraft = ref('')
const submitting = ref(false)
const activeImage = ref(0)
const videoError = ref(false)
const videoRef = ref(null)
const needsTap = ref(false)

// 进入视频笔记后自动播放（带声音）；被浏览器拦截时给出「点击播放」入口
async function tryAutoPlay() {
  const video = videoRef.value
  if (!video) return
  video.volume = 0.8
  try {
    await video.play()
  } catch {
    needsTap.value = true
  }
}

function tapPlay() {
  const video = videoRef.value
  if (!video) return
  needsTap.value = false
  video.muted = false
  video.volume = 0.8
  video.play().catch(() => {})
}

const images = computed(() => note.value?.images || [])
const paragraphs = computed(() =>
  (note.value?.content || '')
    .split(/\n+/)
    .map((item) => item.trim())
    .filter(Boolean)
)

async function load() {
  loading.value = true
  videoError.value = false
  needsTap.value = false
  try {
    note.value = await noteApi.detail(route.params.id)
  } catch {
    router.replace('/notes')
  } finally {
    loading.value = false
  }
  await nextTick()
  tryAutoPlay()
  loadComments(true)
}

async function loadComments(focus = false) {
  const hashId = focus ? Number((route.hash.match(/^#comment-(\d+)/) || [])[1]) || 0 : 0
  const data = await commentApi.page({
    targetType: 2,
    targetId: route.params.id,
    page: commentPage.value,
    size: hashId ? 100 : 10,
    sort: commentSort.value
  })
  comments.value = data.records
  commentTotal.value = data.total
  if (hashId) {
    const idx = data.records.findIndex((item) =>
      item.id === hashId || (item.replies || []).some((reply) => reply.id === hashId)
    )
    if (idx >= 10) {
      const targetPage = Math.floor(idx / 10) + 1
      commentPage.value = targetPage
      comments.value = data.records.slice((targetPage - 1) * 10, targetPage * 10)
    }
    await nextTick()
    const target = document.getElementById(`comment-${hashId}`)
    if (target) {
      target.scrollIntoView({ block: 'center' })
      target.classList.add('is-target')
      setTimeout(() => target.classList.remove('is-target'), 4200)
    }
  }
}

function setCommentSort(value) {
  if (commentSort.value === value) return
  commentSort.value = value
  commentPage.value = 1
  loadComments()
}

async function toggleLike() {
  if (!auth.isLogin) return showWarning('登录后才能点赞')
  const value = await noteApi.like(note.value.id, !note.value.liked)
  note.value.liked = value
  note.value.likeCount += value ? 1 : -1
  action(`${value ? '已点赞' : '已取消点赞'} · ${note.value.likeCount}`, value ? 'success' : 'info', 'like')
}

async function toggleFavorite() {
  if (!auth.isLogin) return showWarning('登录后才能收藏')
  const value = await noteApi.favorite(note.value.id, !note.value.favorited)
  note.value.favorited = value
  note.value.favoriteCount += value ? 1 : -1
  action(`${value ? '已收藏' : '已取消收藏'} · ${note.value.favoriteCount}`, value ? 'success' : 'info', 'favorite')
}

function startReply(comment, target = null) {
  if (!auth.isLogin) return showWarning('登录后才能回复留言')
  const nextTarget = target || comment
  // 再次点击同一个“回复”则收起回复框
  if (replyTo.value?.id === comment.id && replyTarget.value?.id === nextTarget.id) {
    cancelReply()
    return
  }
  replyTo.value = comment
  replyTarget.value = nextTarget
  replyDraft.value = ''
}

function cancelReply() {
  replyTo.value = null
  replyTarget.value = null
  replyDraft.value = ''
}

async function submitComment() {
  if (!auth.isLogin) return showWarning('登录后才能发布留言')
  if (!draft.value.trim()) return showWarning('先写点什么吧')
  submitting.value = true
  try {
    await commentApi.add({
      targetType: 2,
      targetId: Number(route.params.id),
      content: draft.value.trim()
    })
    draft.value = ''
    commentPage.value = 1
    await loadComments()
    note.value.commentCount += 1
    showSuccess('评论已发布')
  } finally {
    submitting.value = false
  }
}

// 回复直接出现在被回复留言的下方，避免跑到顶部编辑框
async function submitReply(comment) {
  if (!auth.isLogin) return showWarning('登录后才能回复留言')
  if (!replyDraft.value.trim()) return showWarning('先写点什么吧')
  submitting.value = true
  try {
    await commentApi.add({
      targetType: 2,
      targetId: Number(route.params.id),
      content: replyDraft.value.trim(),
      parentId: replyTarget.value?.id || comment.id
    })
    cancelReply()
    commentPage.value = 1
    await loadComments()
    note.value.commentCount += 1
    showSuccess('回复已发布')
  } finally {
    submitting.value = false
  }
}

// 输入框：连续空行最多 3 行，避免一直回车把输入框撑得过高（退格删除不受影响）
function limitConsecutiveEnters(event, value) {
  if (event.isComposing || event.key !== 'Enter') return
  const trailing = (value.match(/\n*$/) || [''])[0].length
  if (trailing >= 3) event.preventDefault()
}

function guardReplyEnter(event) {
  limitConsecutiveEnters(event, replyDraft.value)
}

function guardCommentEnter(event) {
  limitConsecutiveEnters(event, draft.value)
}

async function removeComment(comment) {
  await ElMessageBox.confirm('确定删除这条评论吗？', '提示', { type: 'warning' })
  await commentApi.remove(comment.id)
  showSuccess('已删除')
  loadComments()
}

async function removeNote() {
  await ElMessageBox.confirm('删除后不可恢复，确定删除这篇探店笔记吗？', '删除笔记', { type: 'warning' })
  await noteApi.remove(note.value.id)
  showSuccess('笔记已删除')
  router.push('/me?tab=notes')
}

async function copyLink() {
  const copied = await copyText(targetUrl(2, note.value.id))
  const count = await recordShare(2, note.value.id)
  if (count != null) note.value.shareCount = count
  showSuccess(copied ? '链接已复制，去分享给朋友吧' : '分享已记录')
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="page">
    <div v-if="!note" class="container detail-skeleton">
      <div class="sk-article">
        <el-skeleton animated :rows="12" />
      </div>
    </div>
    <div v-if="note" class="container detail">
      <div class="article">
        <div class="crumb muted">
          <router-link to="/notes">探店笔记</router-link> / {{ note.title }}
        </div>
        <h1 class="display">{{ note.title }}</h1>
        <div class="author-bar">
          <!-- 只有头像与昵称跳转主页，发布时间不在链接内，点击时间不会跳转 -->
          <div class="author">
            <router-link
              :to="`/users/${note.author?.id}`"
              class="author-link"
              :title="`进入 ${note.author?.nickname || ''} 的主页`"
            >
              <img :src="note.author?.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
            </router-link>
            <div>
              <div class="author-name">
                <router-link
                  :to="`/users/${note.author?.id}`"
                  class="author-name-link"
                  :title="`进入 ${note.author?.nickname || ''} 的主页`"
                >
                  <strong>{{ note.author?.nickname }}</strong>
                </router-link>
                <RoleTag :role="note.author?.role" size="sm" />
              </div>
              <small class="muted">{{ note.createTime }} · {{ note.viewCount }} 次浏览</small>
            </div>
          </div>
          <div class="author-actions">
            <el-tag v-if="note.status === 0" type="warning" effect="plain">审核中</el-tag>
            <el-tag v-else-if="note.status === 2" type="danger" effect="plain">未通过</el-tag>
            <el-dropdown v-if="note.mine || auth.isAdmin" trigger="click">
              <el-button text>管理</el-button>
              <template #dropdown>
                <el-dropdown-menu>
          <el-dropdown-item v-if="note.mine && auth.canCreateNote" @click="router.push(`/notes/${note.id}/edit`)">编辑笔记</el-dropdown-item>
          <el-dropdown-item v-else-if="note.mine" disabled>认证创作者后可编辑</el-dropdown-item>
                  <el-dropdown-item @click="removeNote">删除笔记</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>

        <div v-if="note.auditRemark" class="audit-tip">审核意见：{{ note.auditRemark }}</div>

        <div v-if="!(note.type === 2 && note.videoUrl)" class="cover-wrap">
          <img v-if="images[activeImage] || note.cover" :src="images[activeImage] || note.cover" :alt="note.title" />
          <MediaPlaceholder v-else text="暂未上传实图" />
          <div v-if="images.length > 1" class="thumbs">
            <img
              v-for="(img, index) in images"
              :key="img"
              :src="img"
              :class="{ active: activeImage === index }"
              @click="activeImage = index"
            />
          </div>
        </div>

        <div v-if="note.type === 2 && note.videoUrl" class="video-box">
          <video
            v-if="!videoError"
            ref="videoRef"
            :src="note.videoUrl"
            :poster="note.cover"
            controls
            autoplay
            playsinline
            preload="auto"
            @error="videoError = true"
          />
          <div v-else class="video-fallback">
              <img v-if="note.cover" :src="note.cover" :alt="note.title" />
              <MediaPlaceholder v-else text="暂未上传实图" />
            <span>视频暂时无法播放，先看看封面吧</span>
          </div>
          <button v-if="needsTap && !videoError" class="play-gate" @click="tapPlay">
            <el-icon><VideoPlay /></el-icon>
            点击播放（有声）
          </button>
        </div>

        <div class="content">
          <p v-for="(para, index) in paragraphs" :key="index">{{ para }}</p>
        </div>

        <div v-if="note.tags?.length" class="chip-row" style="margin-top: 22px">
          <router-link
            v-for="tag in note.tags"
            :key="tag"
            :to="{ name: 'notes', query: { keyword: tag } }"
            class="tag"
          >
            # {{ tag }}
          </router-link>
        </div>

        <div class="actions">
          <el-button
            class="action-btn like-btn"
            :class="{ on: note.liked }"
            round
            size="large"
            @click="toggleLike"
          >
            <ThumbIcon :filled="note.liked" /> {{ note.liked ? '已点赞' : '点赞' }} {{ note.likeCount }}
          </el-button>
          <el-button
            class="action-btn fav-btn"
            :class="{ on: note.favorited }"
            round
            size="large"
            @click="toggleFavorite"
          >
            <FavoriteIcon :filled="note.favorited" /> {{ note.favorited ? '已收藏' : '收藏' }} {{ note.favoriteCount }}
          </el-button>
          <el-button class="action-btn share-btn" round size="large" @click="copyLink">
            <el-icon><Share /></el-icon> 分享 {{ note.shareCount || 0 }}
          </el-button>
        </div>

        <section class="comments">
          <div class="comments-head">
            <h3>食客留言 <span class="muted">({{ note.commentCount }})</span></h3>
            <div class="sort-toggle">
              <span :class="{ on: commentSort === 'desc' }" @click="setCommentSort('desc')">最新</span>
              <span :class="{ on: commentSort === 'asc' }" @click="setCommentSort('asc')">最早</span>
            </div>
          </div>
          <div class="comment-editor">
            <el-input
              v-model="draft"
              type="textarea"
              :autosize="{ minRows: 3 }"
              resize="none"
              maxlength="1000"
              show-word-limit
              @keydown="guardCommentEnter"
              placeholder="说说你的看法，或者补充一家同类好店…"
            />
            <div class="editor-foot">
              <span class="muted">回复某条留言时，请点击留言下方的「回复」。</span>
              <el-button type="primary" :loading="submitting" @click="submitComment">发布留言</el-button>
            </div>
          </div>

          <div v-if="!comments.length" class="muted" style="padding: 26px 0">还没有留言，来做第一个分享的人。</div>
        <div
          v-for="comment in comments"
          :id="`comment-${comment.id}`"
          :key="comment.id"
          class="comment-item"
        >
            <router-link :to="`/users/${comment.user?.id}`" class="avatar-link" :title="`进入 ${comment.user?.nickname || ''} 的主页`">
              <img class="avatar" :src="comment.user?.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
            </router-link>
            <div class="comment-main">
              <div class="comment-head">
                <router-link class="comment-author" :to="`/users/${comment.user?.id}`">{{ comment.user?.nickname }}</router-link>
                <RoleTag :role="comment.user?.role" size="sm" />
                <RoleTag v-if="note.author?.id && comment.user?.id === note.author.id" author size="sm" />
                <small class="comment-time">{{ comment.createTime }}</small>
              </div>
              <p class="comment-text">{{ comment.content }}</p>
              <div class="comment-ops">
                <button type="button" class="op-btn" @click="startReply(comment)">
                  <el-icon><ChatDotRound /></el-icon>
                  回复
                </button>
                <button v-if="comment.canDelete" type="button" class="op-btn danger" @click="removeComment(comment)">
                  <el-icon><Delete /></el-icon>
                  删除
                </button>
              </div>

              <div v-if="replyTo && replyTo.id === comment.id && replyTarget?.id === comment.id" class="inline-reply">
                <div class="inline-title">
                  回复 <b>@{{ replyTarget?.user?.nickname || comment.user?.nickname }}</b>
                </div>
                <el-input
                  v-model="replyDraft"
                  type="textarea"
                  :autosize="{ minRows: 2 }"
                  resize="none"
                  maxlength="500"
                  @keydown="guardReplyEnter"
                  :placeholder="`回复 @${replyTarget?.user?.nickname || comment.user?.nickname}：`"
                />
                <div class="inline-foot">
                  <a class="muted" @click="cancelReply">取消</a>
                  <el-button type="primary" size="small" :loading="submitting" @click="submitReply(comment)">
                    发布回复
                  </el-button>
                </div>
              </div>

              <div v-if="comment.replies?.length" class="reply-list">
            <div v-for="reply in comment.replies" :id="`comment-${reply.id}`" :key="reply.id" class="reply-item">
                  <router-link :to="`/users/${reply.user?.id}`" class="reply-avatar" :title="`进入 ${reply.user?.nickname || ''} 的主页`">
                    <img :src="reply.user?.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
                  </router-link>
                  <div class="reply-body">
                    <div class="reply-head">
                      <router-link class="reply-name" :to="`/users/${reply.user?.id}`">{{ reply.user?.nickname }}</router-link>
                      <RoleTag :role="reply.user?.role" size="sm" />
                      <template v-if="reply.replyUser">
                        <span class="reply-arrow">回复</span>
                        <router-link class="reply-name" :to="`/users/${reply.replyUser.id}`">@{{ reply.replyUser.nickname }}</router-link>
                      </template>
                      <small class="comment-time">{{ reply.createTime }}</small>
                    </div>
                    <p class="reply-text">{{ reply.content }}</p>
                    <div class="comment-ops">
                      <button type="button" class="op-btn" @click="startReply(comment, reply)">
                        <el-icon><ChatDotRound /></el-icon>
                        回复
                      </button>
                      <button v-if="reply.canDelete" type="button" class="op-btn danger" @click="removeComment(reply)">
                        <el-icon><Delete /></el-icon>
                        删除
                      </button>
                    </div>
                    <div v-if="replyTo && replyTo.id === comment.id && replyTarget?.id === reply.id" class="inline-reply">
                      <div class="inline-title">
                        回复 <b>@{{ reply.user?.nickname }}</b>
                      </div>
                      <el-input
                        v-model="replyDraft"
                        type="textarea"
                        :autosize="{ minRows: 2 }"
                        resize="none"
                        maxlength="500"
                        @keydown="guardReplyEnter"
                        :placeholder="`回复 @${reply.user?.nickname || ''}：`"
                      />
                      <div class="inline-foot">
                        <a class="muted" @click="cancelReply">取消</a>
                        <el-button type="primary" size="small" :loading="submitting" @click="submitReply(comment)">
                          发布回复
                        </el-button>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
          <div v-if="commentTotal > 10" class="pager">
            <el-pagination
              v-model:current-page="commentPage"
              background
              layout="prev, pager, next"
              :page-size="10"
              :total="commentTotal"
              @current-change="loadComments"
            />
          </div>
        </section>
      </div>

      <aside class="sidebar">
        <div v-if="note.shopId" class="card shop-box">
          <div class="muted" style="font-size: 14px; letter-spacing: 2px">TA 去的店</div>
          <h3>{{ note.shopName }}</h3>
          <div class="muted">{{ note.shopRegion }}</div>
          <el-button type="primary" plain round style="margin-top: 14px" @click="router.push(`/shops/${note.shopId}`)">
            查看店铺详情
          </el-button>
        </div>
        <div class="card author-box">
          <router-link :to="`/users/${note.author?.id}`" class="author-avatar" :title="`进入 ${note.author?.nickname || ''} 的主页`">
            <img :src="note.author?.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
          </router-link>
          <router-link :to="`/users/${note.author?.id}`" class="author-name-link">
            <h4>{{ note.author?.nickname }}</h4>
          </router-link>
          <p class="muted">{{ note.author?.bio || '这个人很爱吃，还没写简介。' }}</p>
          <el-button round @click="router.push(`/users/${note.author?.id}`)">TA 的主页</el-button>
        </div>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.detail-skeleton .sk-article {
  min-height: 720px;
  background: #fff;
  border-radius: 22px;
  padding: 28px;
  border: 1px solid var(--line);
  box-shadow: var(--shadow);
}

.detail {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: 32px;
  align-items: start;
}

.crumb {
  font-size: 15px;
  margin-bottom: 14px;
}

.article h1 {
  font-size: clamp(26px, 3.2vw, 36px);
  line-height: 1.3;
  margin: 0 0 16px;
}

.author-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--line);
}

.author-bar .author {
  display: flex;
  gap: 10px;
  align-items: center;
}

.author-bar .author-link,
.author-bar .author-name-link {
  color: inherit;
}

.author-bar .author-name-link:hover strong {
  color: var(--brand);
}

.author-bar .author img {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  object-fit: cover;
}

.author-bar .author small {
  display: block;
  margin-top: 3px;
  font-size: 14px;
}

.author-bar .author-name {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.creator-tag {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 2px 8px;
  border-radius: 999px;
  background: linear-gradient(135deg, #fff7e3, #ffe7b8);
  border: 1px solid rgba(190, 138, 40, 0.35);
  color: #96660e;
  font-size: 13px;
  font-weight: 500;
  line-height: 18px;
}

.creator-tag .el-icon {
  font-size: 13px;
}

.foodie-tag {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(226, 85, 47, 0.08);
  border: 1px solid rgba(226, 85, 47, 0.18);
  color: #b8532f;
  font-size: 13px;
  font-weight: 500;
}

.audit-tip {
  margin-top: 18px;
  padding: 12px 16px;
  border-radius: 12px;
  background: #fff4e5;
  color: #b45309;
  font-size: 15px;
}

.cover-wrap {
  margin: 22px 0;
}

.cover-wrap > img {
  width: 100%;
  border-radius: 18px;
  aspect-ratio: 16 / 10;
  object-fit: cover;
  background: #f5ece3;
}

.thumbs {
  display: flex;
  gap: 10px;
  margin-top: 10px;
  overflow-x: auto;
}

.thumbs img {
  width: 76px;
  height: 60px;
  object-fit: cover;
  border-radius: 10px;
  opacity: 0.6;
  cursor: pointer;
  border: 2px solid transparent;
}

.thumbs img.active {
  opacity: 1;
  border-color: var(--brand);
}

.video-box video {
  display: block;
  width: auto;
  max-width: 100%;
  border-radius: 18px;
  background: #000;
  max-height: 560px;
  margin: 0 auto;
}

.video-box {
  position: relative;
  margin-bottom: 26px;
}

.play-gate {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 22px;
  border: none;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.62);
  color: #fff;
  font-size: 16px;
  cursor: pointer;
  backdrop-filter: blur(2px);
  transition: background 0.2s;
}

.play-gate:hover {
  background: var(--brand);
}

.video-fallback {
  position: relative;
  border-radius: 18px;
  overflow: hidden;
  margin-bottom: 20px;
  background: #1d1410;
}

.video-fallback img {
  width: 100%;
  max-height: 520px;
  object-fit: cover;
  opacity: 0.75;
}

.video-fallback span {
  position: absolute;
  left: 50%;
  bottom: 18px;
  transform: translateX(-50%);
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  font-size: 14px;
  white-space: nowrap;
}

.content p {
  line-height: 1.95;
  font-size: 17px;
  color: var(--ink-2);
  margin: 0 0 16px;
  white-space: pre-wrap;
}

.actions {
  display: flex;
  gap: 10px;
  padding: 20px 0;
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
  margin-top: 8px;
}

.action-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: background-color 0.2s, color 0.2s, border-color 0.2s, transform 0.2s;
}

.action-btn.on {
  transform: translateY(-1px);
}

.like-btn.on {
  background: rgba(226, 85, 47, 0.12);
  border-color: rgba(226, 85, 47, 0.4);
  color: var(--brand);
  font-weight: 600;
}

.fav-btn.on {
  background: rgba(184, 134, 11, 0.14);
  border-color: rgba(184, 134, 11, 0.45);
  color: #9a6a08;
  font-weight: 600;
}

.action-btn .thumb-icon {
  width: 1.05em;
  height: 1.05em;
}

.comments {
  margin-top: 28px;
}

.comments h3 {
  font-size: 20px;
}

.comments-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.sort-toggle {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 3px;
  border-radius: 999px;
  background: #f7efea;
}

.sort-toggle span {
  padding: 4px 14px;
  border-radius: 999px;
  color: var(--muted);
  font-size: 14px;
  cursor: pointer;
  transition: background-color 0.18s, color 0.18s;
}

.sort-toggle span.on {
  background: #fff;
  color: var(--brand);
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.06);
}

.comment-editor {
  margin: 14px 0 24px;
}

/* 留言输入框与回复框一致：不可拉伸、随行数变高、内部不出现滚动条 */
.comment-editor :deep(.el-textarea__inner) {
  resize: none;
  overflow-y: hidden;
  line-height: 1.7;
}

.editor-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
  font-size: 14px;
}

.editor-foot a {
  color: var(--brand);
  cursor: pointer;
}

.comment-item {
  display: flex;
  gap: 14px;
  padding: 16px 18px;
  margin-bottom: 12px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
}

.comment-item.is-target,
.reply-item.is-target {
  background: #fff1dc;
  border-color: #f4c98f;
  box-shadow: 0 0 0 4px #fff1dc;
  transition: background .5s ease;
}

.comment-item .avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid #fff;
  box-shadow: 0 0 0 1px rgba(226, 85, 47, 0.16);
}

.avatar-link {
  flex: 0 0 auto;
  height: 44px;
}

.avatar-link:hover img {
  box-shadow: 0 0 0 2px rgba(226, 85, 47, 0.4);
}

.comment-main {
  flex: 1;
}

.comment-head {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
}

.comment-time {
  margin-left: auto;
  color: var(--muted);
  font-size: 13px;
}

.role-tag {
  flex: none;
  display: inline-flex;
  align-items: center;
  padding: 1px 7px;
  border-radius: 999px;
  font-size: 12px;
  line-height: 17px;
  white-space: nowrap;
}

.role-tag.creator {
  background: linear-gradient(135deg, #fff7dd, #f7dd9f);
  border: 1px solid rgba(196, 146, 52, 0.45);
  color: #8a5a0c;
  font-weight: 600;
}

.role-tag.foodie {
  background: rgba(226, 85, 47, 0.08);
  border: 1px solid rgba(226, 85, 47, 0.18);
  color: #c25a33;
}

.role-tag.author {
  background: #3b2a1d;
  border: 1px solid #3b2a1d;
  color: #f7e6c8;
}

.role-tag.sm {
  padding: 0 5px;
  font-size: 11px;
  line-height: 15px;
}

.comment-author {
  color: var(--ink);
  font-weight: 600;
}

.comment-author:hover {
  color: var(--brand);
}

.comment-text {
  margin: 8px 0 10px;
  font-size: 16px;
  line-height: 1.85;
  color: var(--ink-2);
  white-space: pre-wrap;
  word-break: break-word;
}

.comment-ops {
  display: flex;
  align-items: center;
  gap: 8px;
}

.op-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 10px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--muted);
  font-size: 13px;
  font-family: inherit;
  line-height: 1.5;
  cursor: pointer;
  transition: color 0.18s, border-color 0.18s, background-color 0.18s;
}

.op-btn:hover {
  color: var(--brand);
  border-color: rgba(226, 85, 47, 0.45);
  background: #fff8f3;
}

.op-btn.danger:hover {
  color: #c0392b;
  border-color: rgba(192, 57, 43, 0.4);
  background: #fff5f4;
}

.op-btn .el-icon {
  font-size: 13px;
}

.inline-reply {
  margin-top: 10px;
  padding: 12px;
  border-radius: 12px;
  background: #fff8f1;
  border: 1px solid #f6e3d0;
}

.inline-title {
  margin-bottom: 8px;
  color: var(--muted);
  font-size: 13.5px;
}

.inline-title b {
  color: var(--brand);
  font-weight: 600;
}

.inline-foot {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 14px;
  margin-top: 8px;
  font-size: 14px;
}

.inline-foot a {
  cursor: pointer;
}

.inline-foot a:hover {
  color: var(--brand);
}

/* 回复框不可手动拉伸，高度随输入行数变化，内部不出现滚动条 */
.inline-reply :deep(.el-textarea__inner) {
  resize: none;
  overflow-y: hidden;
  line-height: 1.7;
}

.reply-list {
  margin-top: 12px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #fdfaf6;
}

.reply-item {
  display: flex;
  gap: 10px;
  padding: 10px 0;
  scroll-margin-top: 110px;
}

.reply-item + .reply-item {
  border-top: 1px dashed #eddfd1;
}

.reply-body {
  flex: 1;
  min-width: 0;
}

.reply-head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
}

.reply-name {
  color: var(--ink);
  font-weight: 600;
}

.reply-name:hover {
  color: var(--brand);
}

.reply-arrow {
  color: var(--muted);
  font-size: 12.5px;
}

.reply-text {
  margin: 6px 0 8px;
  color: var(--ink-2);
  font-size: 15px;
  line-height: 1.75;
  white-space: pre-wrap;
  word-break: break-word;
}

.reply-avatar {
  flex: 0 0 auto;
}

.reply-avatar img {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
}

.reply-body {
  flex: 1;
  min-width: 0;
}

.reply-head {
  display: flex;
  align-items: center;
  gap: 5px;
  flex-wrap: wrap;
  font-size: 14px;
}

.reply-name {
  color: var(--ink-2);
  font-weight: 600;
}

.reply-name:hover {
  color: var(--brand);
}

.reply-body p {
  margin: 3px 0 0;
  color: var(--ink-2);
}

.reply-ops {
  margin-top: 2px;
  font-size: 13px;
  color: var(--muted);
}

.reply-ops a {
  cursor: pointer;
}

.reply-ops a:hover {
  color: var(--brand);
}

.reply-del {
  margin-left: 8px;
  color: var(--brand);
  cursor: pointer;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 18px;
}

.sidebar {
  position: sticky;
  top: 90px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.shop-box,
.author-box {
  padding: 20px;
  text-align: left;
}

.shop-box h3 {
  margin: 8px 0 6px;
  font-size: 19px;
}

.author-avatar {
  display: inline-block;
}

.author-name-link:hover h4 {
  color: var(--brand);
}

.author-box {
  text-align: center;
}

.author-box img {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  margin: 0 auto 10px;
  object-fit: cover;
}

.author-box h4 {
  margin: 0 0 6px;
}

.author-box p {
  font-size: 15px;
  line-height: 1.7;
  margin: 0 0 14px;
}

@media (max-width: 900px) {
  .detail {
    grid-template-columns: 1fr;
  }
  .sidebar {
    position: static;
  }
}
</style>
