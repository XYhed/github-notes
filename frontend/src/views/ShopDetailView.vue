<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import MediaPlaceholder from '@/components/MediaPlaceholder.vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { action, showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { commentApi, noteApi, shopApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import NoteCard from '@/components/NoteCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import RoleTag from '@/components/RoleTag.vue'
import FavoriteIcon from '@/components/FavoriteIcon.vue'
import { useStableListHeight } from '@/composables/useStableListHeight'
import { copyText, recordShare, targetUrl } from '@/utils/share'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const shop = ref(null)
const notes = ref([])
const noteTotal = ref(0)
const comments = ref([])
const commentTotal = ref(0)
const commentPage = ref(1)
const commentSort = ref('desc')
const activeImage = ref(0)
const reviewListRef = ref(null)
const { minHeight: reviewMinHeight, measure: measureReviews } = useStableListHeight(reviewListRef)

const form = reactive({ rating: 5, content: '', withRating: true })
const submitting = ref(false)
const replyingId = ref(0)
const replyDraft = ref('')
const replying = ref(false)

const gallery = computed(() => {
  if (!shop.value) return []
  const imgs = shop.value.images?.length ? shop.value.images : [shop.value.cover]
  return imgs.filter(Boolean)
})

async function load() {
  loading.value = true
  try {
    shop.value = await shopApi.detail(route.params.id)
  } catch {
    router.replace('/shops')
    return
  } finally {
    loading.value = false
  }
  const hashId = Number((route.hash.match(/^#comment-(\d+)/) || [])[1]) || 0
  const [noteData, commentData] = await Promise.all([
    noteApi.page({ shopId: route.params.id, page: 1, size: 8 }),
    commentApi.page({ targetType: 1, targetId: route.params.id, page: 1, size: hashId ? 100 : 10, sort: commentSort.value })
  ])
  notes.value = noteData.records
  noteTotal.value = noteData.total
  comments.value = commentData.records
  commentTotal.value = commentData.total
  if (hashId) {
    const idx = commentData.records.findIndex((item) => item.id === hashId)
    if (idx >= 10) {
      const targetPage = Math.floor(idx / 10) + 1
      commentPage.value = targetPage
      comments.value = commentData.records.slice((targetPage - 1) * 10, targetPage * 10)
    }
    await nextTick()
    const target = document.getElementById(`comment-${hashId}`)
    if (target) {
      target.scrollIntoView({ block: 'center' })
      target.classList.add('is-target')
      setTimeout(() => target.classList.remove('is-target'), 4200)
    }
  }
  measureReviews()
}

async function loadComments() {
  const data = await commentApi.page({
    targetType: 1,
    targetId: route.params.id,
    page: commentPage.value,
    size: 10,
    sort: commentSort.value
  })
  comments.value = data.records
  commentTotal.value = data.total
  measureReviews()
}

function setCommentSort(value) {
  if (commentSort.value === value) return
  commentSort.value = value
  commentPage.value = 1
  loadComments()
}

async function toggleFavorite() {
  if (!auth.isLogin) return showWarning('登录后才能收藏')
  const value = await shopApi.favorite(shop.value.id, !shop.value.favorited)
  shop.value.favorited = value
  shop.value.favoriteCount += value ? 1 : -1
  action(`${value ? '已收藏' : '已取消收藏'} · ${shop.value.favoriteCount}`, value ? 'success' : 'info', 'favorite')
}

async function shareShop() {
  const copied = await copyText(targetUrl(1, shop.value.id))
  const count = await recordShare(1, shop.value.id)
  if (count != null) shop.value.shareCount = count
  action(copied ? '链接已复制，分享成功' : '分享已记录', 'success', 'share')
}

function startReply(comment) {
  if (!auth.isLogin) return showWarning('登录后才能回复留言')
  replyingId.value = replyingId.value === comment.id ? 0 : comment.id
  replyDraft.value = ''
}

async function submitReply(comment) {
  if (!replyDraft.value.trim()) return showWarning('写几句回复吧')
  replying.value = true
  try {
    await commentApi.add({
      targetType: 1,
      targetId: Number(route.params.id),
      parentId: comment.id,
      content: replyDraft.value.trim()
    })
    replyingId.value = 0
    replyDraft.value = ''
    await loadComments()
    showSuccess('回复已发布')
  } catch (e) {
    // 接口已统一提示
  } finally {
    replying.value = false
  }
}

// 与食客留言一致：连续回车最多 3 次，退格删除不受影响
function guardEnter(event) {
  if (event.isComposing || event.key !== 'Enter') return
  const trailing = (form.content.match(/\n*$/) || [''])[0].length
  if (trailing >= 3) event.preventDefault()
}

async function submitComment() {
  if (!auth.isLogin) return showWarning('登录后才能发布留言')
  if (!form.content.trim()) return showWarning('写几句真实感受吧')
  submitting.value = true
  try {
    await commentApi.add({
      targetType: 1,
      targetId: Number(route.params.id),
      content: form.content.trim(),
      rating: form.withRating ? form.rating : null
    })
    form.content = ''
    form.rating = 5
    form.withRating = true
    commentPage.value = 1
    await loadComments()
    shop.value = await shopApi.detail(route.params.id)
    showSuccess('评价已发布')
  } catch (e) {
    // 接口已统一弹出错误提示，这里只吞掉异常，避免控制台出现未处理的 Promise 拒绝
  } finally {
    submitting.value = false
  }
}

async function removeComment(comment) {
  await ElMessageBox.confirm('确定删除这条评价吗？', '提示', { type: 'warning' })
  await commentApi.remove(comment.id)
  showSuccess('已删除')
  loadComments()
  shop.value = await shopApi.detail(route.params.id)
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="page">
    <div v-if="!shop" class="container detail-skeleton">
      <div class="sk-hero">
        <el-skeleton-item variant="image" class="sk-img" />
        <div class="sk-info">
          <el-skeleton animated :rows="5" />
        </div>
      </div>
      <div class="sk-section">
        <el-skeleton animated :rows="3" />
      </div>
    </div>
    <div v-if="shop" class="container">
      <div class="hero-card">
        <div class="gallery">
          <img v-if="gallery.length" :src="gallery[activeImage]" :alt="shop.name" />
          <MediaPlaceholder v-else text="暂未上传店铺实图" />
          <div v-if="gallery.length > 1" class="gallery-thumbs">
            <img
              v-for="(img, index) in gallery"
              :key="img"
              :src="img"
              :class="{ active: activeImage === index }"
              @click="activeImage = index"
            />
          </div>
        </div>
        <div class="info">
          <div class="chip-row">
            <span class="tag">{{ shop.categoryName }}</span>
            <span class="tag gray">{{ shop.region }}</span>
            <span v-if="shop.status === 0" class="tag gray">已下架</span>
          </div>
          <h1 class="display">{{ shop.name }}</h1>
          <div class="stats">
            <div><strong class="score">★ {{ shop.score || '暂无' }}</strong><span>{{ commentTotal }} 条评价</span></div>
            <div><strong>¥{{ shop.avgPrice }}</strong><span>人均消费</span></div>
            <div><strong>{{ shop.viewCount }}</strong><span>浏览</span></div>
            <div><strong>{{ shop.favoriteCount }}</strong><span>收藏</span></div>
            <div><strong>{{ shop.shareCount || 0 }}</strong><span>分享</span></div>
          </div>
          <ul class="facts">
            <li><el-icon><Location /></el-icon> {{ shop.address }}</li>
            <li>
              <el-icon><Clock /></el-icon> {{ shop.businessHours || '营业时间待补充' }}
              <span
                v-if="shop.openNow === true || shop.openNow === false"
                class="open-tag"
                :class="shop.openNow ? 'open' : 'closed'"
              >{{ shop.openNow ? '营业中' : '已打烊' }}</span>
            </li>
            <li v-if="shop.phone"><el-icon><Phone /></el-icon> {{ shop.phone }}</li>
          </ul>
          <p class="desc">{{ shop.description }}</p>
          <div class="chip-row" style="margin-top: 14px">
            <span v-for="tag in shop.tags" :key="tag" class="tag gray"># {{ tag }}</span>
          </div>
          <div class="info-actions">
            <el-button type="primary" size="large" round @click="toggleFavorite">
              <FavoriteIcon :filled="shop.favorited" /> {{ shop.favorited ? '已收藏' : '收藏店铺' }}
            </el-button>
            <el-button size="large" round @click="shareShop">
              <el-icon><Share /></el-icon> 分享
            </el-button>
            <el-button size="large" round @click="router.push({ name: 'note-create', query: { shopId: shop.id } })">
              写探店笔记            </el-button>
          </div>
        </div>
      </div>

      <section v-if="shop.dishes?.length" class="block">
        <div class="section-head" style="margin-top: 32px">
          <div>
            <h2 class="display">招牌菜品</h2>
            <div class="sub">Signature Dishes</div>
          </div>
        </div>
        <div class="dish-grid">
          <div v-for="dish in shop.dishes" :key="dish.id" class="dish-card">
                <img v-if="dish.image" :src="dish.image" :alt="dish.name" />
                <MediaPlaceholder v-else compact text="暂无实图" />
            <div class="dish-body">
              <div class="dish-head">
                <strong>{{ dish.name }}</strong>
                <span class="price">¥{{ dish.price }}</span>
              </div>
              <p class="muted line-clamp-2">{{ dish.description }}</p>
              <span v-if="dish.isRecommend === 1" class="tag">店主推荐</span>
            </div>
          </div>
        </div>
      </section>

      <section class="block">
        <div class="section-head">
          <div>
            <h2 class="display">这家店的探店笔记</h2>
            <div class="sub">Community Stories</div>
          </div>
          <router-link :to="{ name: 'notes', query: { shopId: shop.id, keyword: shop.name } }" class="link-more">
            查看全部 {{ noteTotal }} 篇 →          </router-link>
        </div>
        <div v-if="notes.length" class="note-grid shop-notes">
          <NoteCard v-for="note in notes" :key="note.id" :note="note" />
        </div>
        <EmptyState
          v-else
          compact
          icon="Notebook"
          title="还没有这家店的探店笔记"
          description="来写第一篇，记录你在这家店的一餐。"
        />
      </section>

      <section class="block">
        <div class="section-head">
          <div>
            <h2 class="display">食客评价</h2>
            <div class="sub">Reviews & Ratings</div>
          </div>
          <div class="sort-toggle">
            <span :class="{ on: commentSort === 'desc' }" @click="setCommentSort('desc')">最新</span>
            <span :class="{ on: commentSort === 'asc' }" @click="setCommentSort('asc')">最早</span>
          </div>
        </div>

        <div v-if="auth.user?.role !== 'ADMIN'" class="panel review-form">
          <p class="review-tip">
              所有用户都可以评价：每天可打分一次，留言不限次数。
          </p>
          <div class="rate-line">
            <span>总体评分</span>
            <el-rate v-model="form.rating" :disabled="!form.withRating" />
            <el-checkbox v-model="form.withRating" class="rate-toggle">同时打分（每天一次机会）</el-checkbox>
          </div>
          <el-input
            v-model="form.content"
            type="textarea"
            :autosize="{ minRows: 3 }"
            resize="none"
            maxlength="500"
            show-word-limit
            @keydown="guardEnter"
            placeholder="味道、环境、服务、性价比…写下真实的到店体验"
          />
          <div class="submit-line">
            <el-button type="primary" :loading="submitting" @click="submitComment">发布评价</el-button>
          </div>
        </div>

        <div ref="reviewListRef" class="review-list" :style="reviewMinHeight ? { minHeight: reviewMinHeight + 'px' } : undefined">
        <div
          v-for="comment in comments"
          :id="`comment-${comment.id}`"
          :key="comment.id"
          class="review-item"
        >
          <router-link :to="`/users/${comment.user?.id}`" class="review-avatar" :title="`进入 ${comment.user?.nickname || ''} 的主页`">
            <img :src="comment.user?.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
          </router-link>
          <div class="review-main">
            <div class="review-head">
              <router-link class="review-name" :to="`/users/${comment.user?.id}`">{{ comment.user?.nickname }}</router-link>
              <RoleTag :role="comment.user?.role" size="sm" />
              <el-rate v-if="comment.rating" :model-value="comment.rating" disabled size="small" />
              <small class="muted">{{ comment.createTime }}</small>
            </div>
            <p>{{ comment.content }}</p>
            <div class="review-ops">
              <a class="op" @click="startReply(comment)">回复</a>
              <a v-if="comment.canDelete" class="del" @click="removeComment(comment)">删除</a>
            </div>
            <div v-if="replyingId === comment.id" class="reply-box">
              <el-input
                v-model="replyDraft"
                type="textarea"
          :autosize="{ minRows: 2 }"
          resize="none"
          maxlength="300"
          show-word-limit
          @keydown="guardEnter"
          placeholder="回复这条评价…"
              />
              <div class="reply-actions">
                <el-button size="small" @click="replyingId = 0">取消</el-button>
                <el-button size="small" type="primary" :loading="replying" @click="submitReply(comment)">回复</el-button>
              </div>
            </div>
            <div v-if="comment.replies?.length" class="reply-list">
              <div v-for="reply in comment.replies" :key="reply.id" class="reply-item">
                <router-link :to="`/users/${reply.user?.id}`" class="reply-avatar">
                  <img :src="reply.user?.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
                </router-link>
                <div class="reply-main">
                  <div class="reply-head">
                    <router-link class="reply-name" :to="`/users/${reply.user?.id}`">{{ reply.user?.nickname }}</router-link>
                    <RoleTag :role="reply.user?.role" size="sm" />
                    <span v-if="reply.replyUser" class="reply-to">回复 @{{ reply.replyUser.nickname }}</span>
                    <small class="muted">{{ reply.createTime }}</small>
                    <a v-if="reply.canDelete" class="del" @click="removeComment(reply)">删除</a>
                  </div>
                  <p>{{ reply.content }}</p>
                </div>
              </div>
            </div>
          </div>
        </div>
        <EmptyState
          v-if="!comments.length"
          compact
          icon="ChatDotRound"
          title="还没有评价"
          description="你的第一条真实评价，对后来的人很重要。"
        />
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
  </div>
</template>

<style scoped>
.detail-skeleton .sk-hero {
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  gap: 30px;
  background: #fff;
  border-radius: 22px;
  padding: 22px;
  border: 1px solid var(--line);
  box-shadow: var(--shadow);
}

.detail-skeleton .sk-img {
  width: 100%;
  height: 430px;
  border-radius: 18px;
}

.detail-skeleton .sk-section {
  margin-top: 34px;
  background: #fff;
  border-radius: 22px;
  padding: 24px;
  border: 1px solid var(--line);
}

@media (max-width: 960px) {
  .detail-skeleton .sk-hero {
    grid-template-columns: 1fr;
  }

  .detail-skeleton .sk-img {
    height: 260px;
  }
}

.hero-card {
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  gap: 30px;
  background: #fff;
  border-radius: 22px;
  padding: 22px;
  border: 1px solid var(--line);
  box-shadow: var(--shadow);
}

.gallery > img {
  width: 100%;
  aspect-ratio: 4 / 3;
  object-fit: cover;
  border-radius: 18px;
  background: #f5ece3;
}

.gallery > .media-placeholder {
  aspect-ratio: 4 / 3;
  height: auto;
  border-radius: 18px;
}

.gallery-thumbs {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

.gallery-thumbs img {
  width: 68px;
  height: 52px;
  border-radius: 8px;
  object-fit: cover;
  cursor: pointer;
  opacity: 0.55;
  border: 2px solid transparent;
}

.gallery-thumbs img.active {
  opacity: 1;
  border-color: var(--brand);
}

.info h1 {
  margin: 12px 0 14px;
  font-size: 32px;
}

.stats {
  display: flex;
  gap: 26px;
  padding: 14px 0;
  border-top: 1px dashed var(--line);
  border-bottom: 1px dashed var(--line);
}

.stats strong {
  display: block;
  font-size: 20px;
}

.stats span {
  color: var(--muted);
  font-size: 14px;
}

.facts {
  list-style: none;
  padding: 14px 0 0;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 7px;
  color: var(--ink-2);
  font-size: 16px;
}

.facts li {
  display: flex;
  align-items: center;
  gap: 8px;
}

.open-tag {
  padding: 1px 7px;
  border-radius: 6px;
  font-size: 13px;
  line-height: 20px;
  white-space: nowrap;
}

.open-tag.open {
  background: #e8f7ee;
  color: #1f8b4c;
}

.open-tag.closed {
  background: #f1f1f1;
  color: #8a8a8a;
}

.desc {
  color: var(--muted);
  line-height: 1.8;
  font-size: 16px;
  margin: 14px 0 0;
}

.info-actions {
  display: flex;
  gap: 10px;
  margin-top: 18px;
}

.dish-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.dish-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
  overflow: hidden;
}

.dish-card img {
  width: 100%;
  aspect-ratio: 4 / 3;
  object-fit: cover;
  background: #f7efe6;
}

.dish-body {
  padding: 10px 12px 12px;
}

.dish-head {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  align-items: baseline;
}

.dish-body p {
  margin: 5px 0 8px;
  font-size: 14px;
  line-height: 1.6;
  min-height: 36px;
}

.review-form {
  padding: 20px;
  margin-bottom: 18px;
}

.review-form :deep(.el-textarea__inner) {
  resize: none;
  overflow-y: hidden;
  line-height: 1.7;
}

.review-tip {
  margin: 0 0 12px;
  padding: 8px 12px;
  border-radius: 10px;
  background: #fdf6ec;
  color: #8a5a2b;
  font-size: 13px;
  line-height: 1.6;
}

.rate-toggle {
    margin-left: 6px;
  }

  .rate-line {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 12px;
  font-size: 16px;
  color: var(--ink-2);
}

.submit-line {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.review-item {
  display: flex;
  gap: 12px;
  padding: 18px 0;
  border-bottom: 1px dashed var(--line);
  scroll-margin-top: 96px;
}

.review-item.is-target {
  background: #fff1dc;
  border-radius: 12px;
  box-shadow: 0 0 0 8px #fff1dc;
  transition: background .5s ease;
}

.review-item img {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  object-fit: cover;
}

.review-avatar {
  flex: 0 0 auto;
  height: 40px;
}

.review-name {
  color: var(--ink);
  font-weight: 600;
}

.review-name:hover {
  color: var(--brand);
}

.review-main {
  flex: 1;
}

.review-head {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 15px;
}

.review-main p {
  margin: 8px 0 4px;
  line-height: 1.8;
  color: var(--ink-2);
}

.del {
  font-size: 14px;
  color: var(--muted);
  cursor: pointer;
}

.del:hover {
  color: var(--brand);
}

.review-ops {
  display: flex;
  align-items: center;
  gap: 16px;
}

.op {
  font-size: 14px;
  color: var(--muted);
  cursor: pointer;
}

.op:hover {
  color: var(--brand);
}

.reply-box {
  margin-top: 10px;
  padding: 10px 12px;
  background: #fdfaf6;
  border: 1px solid var(--line);
  border-radius: 12px;
}

.reply-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 8px;
}

.reply-list {
  margin-top: 10px;
  padding: 4px 12px;
  background: #fdfaf6;
  border-radius: 12px;
}

.reply-item {
  display: flex;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px dashed var(--line);
}

.reply-item:last-child {
  border-bottom: none;
}

.reply-avatar img {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
}

.reply-main {
  flex: 1;
  min-width: 0;
}

.reply-head {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 14px;
}

.reply-name {
  color: var(--ink);
  font-weight: 600;
}

.reply-name:hover {
  color: var(--brand);
}

.reply-to {
  color: var(--muted);
  font-size: 13px;
}

.reply-main p {
  margin: 4px 0 0;
  font-size: 15px;
  line-height: 1.7;
  color: var(--ink-2);
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 20px;
}

@media (max-width: 1000px) {
  .shop-notes > * {
    width: calc((100% - 18px) / 2);
  }
}

@media (max-width: 760px) {
  .shop-notes > * {
    width: calc((100% - 14px) / 2);
  }
}

@media (max-width: 520px) {
  .shop-notes > * {
    width: 100%;
  }
}

@media (max-width: 900px) {
  .hero-card {
    grid-template-columns: 1fr;
  }
  .dish-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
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
</style>
