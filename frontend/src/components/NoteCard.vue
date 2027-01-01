<template>
  <!-- 封面左上角金标为“平台精选”，由后台编辑笔记时勾选 -->
  <router-link :to="`/notes/${note.id}`" class="note-card" :class="{ creator: note.featured }">
    <div class="cover" :style="coverStyle">
      <img v-if="note.cover" :src="note.cover" :alt="note.title" decoding="async" />
      <MediaPlaceholder v-else text="暂未上传实图" />
        <span v-if="note.featured && !hideBadge" class="verify-badge" title="编辑推荐：平台精选探店内容">
        <el-icon class="badge-icon"><Medal /></el-icon>
        平台精选
      </span>
      <span v-if="note.type === 2" class="video-badge">
        <el-icon><VideoPlay /></el-icon> 视频
      </span>
    </div>
    <div class="body">
      <h3 class="line-clamp-2">{{ note.title }}</h3>
      <div class="shop-line" :class="{ empty: !shopText }">
        <template v-if="shopText">
          <el-icon><Location /></el-icon>
          <span class="line-clamp-1">{{ shopText }}</span>
        </template>
      </div>
      <div class="foot">
        <div
          class="author"
          :class="{ linkable: note.author?.id }"
          role="button"
          :title="note.author?.id ? `进入 ${note.author?.nickname || ''} 的主页` : ''"
          @click.prevent.stop="goAuthor"
        >
          <img :src="note.author?.avatar || '/images/avatars/avatar-1.jpg'" alt="author" />
          <span class="name">{{ note.author?.nickname || '美食爱好者' }}</span>
          <!-- 认证标签只做展示与悬停提示，点击不跳转主页 -->
          <span class="tag-slot" @click.prevent.stop>
            <RoleTag
              :role="note.author?.role"
              size="sm"
              :short="note.author?.role === 'CREATOR'"
            />
          </span>
        </div>
        <div class="stats">
          <button
            v-if="!hideReact"
            type="button"
            class="stat-btn"
            :class="{ on: note.liked }"
            :title="note.liked ? '取消点赞' : '点赞'"
            @click.prevent.stop="toggleLike"
          >
            <ThumbIcon :filled="note.liked" />
            {{ note.likeCount || 0 }}
          </button>
          <button
            v-if="!hideReact"
            type="button"
            class="stat-btn fav"
            :class="{ on: note.favorited }"
            :title="note.favorited ? '取消收藏' : '收藏'"
            @click.prevent.stop="toggleFavorite"
          >
            <FavoriteIcon :filled="note.favorited" />
            {{ note.favoriteCount || 0 }}
          </button>
          <button
            type="button"
            class="stat-btn share"
            title="分享"
            @click.prevent.stop="doShare"
          >
            <el-icon><Share /></el-icon>
            {{ note.shareCount || 0 }}
          </button>
        </div>
      </div>
    </div>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
import MediaPlaceholder from '@/components/MediaPlaceholder.vue'
import { useRoute, useRouter } from 'vue-router'
import { noteApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { action, warn } from '@/utils/message'
import ThumbIcon from '@/components/ThumbIcon.vue'
import RoleTag from '@/components/RoleTag.vue'
import FavoriteIcon from '@/components/FavoriteIcon.vue'
import { copyText, recordShare, targetUrl } from '@/utils/share'

const props = defineProps({
  note: { type: Object, required: true },
  ratio: { type: String, default: '16 / 9' },
  hideBadge: { type: Boolean, default: false },
  hideReact: { type: Boolean, default: false }
})

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const coverStyle = computed(() => ({ aspectRatio: props.ratio }))
const shopText = computed(() => props.note.shopName || props.note.shop?.name || '')
function goAuthor() {
  const id = props.note.author?.id
  if (id) router.push(`/users/${id}`)
}

function ensureLogin() {
  if (auth.isLogin) return true
  warn('登录后才能点赞和收藏')
  return false
}

async function toggleLike() {
  if (!ensureLogin()) return
  const value = await noteApi.like(props.note.id, !props.note.liked)
  props.note.liked = value
  props.note.likeCount = Math.max(0, (props.note.likeCount || 0) + (value ? 1 : -1))
  action(`${value ? '已点赞' : '已取消点赞'} · ${props.note.likeCount}`, value ? 'success' : 'info', 'like')
}

async function toggleFavorite() {
  if (!ensureLogin()) return
  const value = await noteApi.favorite(props.note.id, !props.note.favorited)
  props.note.favorited = value
  props.note.favoriteCount = Math.max(0, (props.note.favoriteCount || 0) + (value ? 1 : -1))
  action(`${value ? '已收藏' : '已取消收藏'} · ${props.note.favoriteCount}`, value ? 'success' : 'info', 'favorite')
}

async function doShare() {
  const copied = await copyText(targetUrl(2, props.note.id))
  const count = await recordShare(2, props.note.id)
  if (count != null) props.note.shareCount = count
  action(copied ? '链接已复制，分享成功' : '分享已记录', 'success', 'share')
}
</script>

<style scoped>
/* 认证创作者的笔记使用淡金色边框，与普通用户区分 */
.note-card.creator {
  border-color: rgba(206, 158, 68, 0.5);
  box-shadow: 0 12px 28px -22px rgba(146, 96, 10, 0.65);
}

.note-card.creator:hover {
  border-color: rgba(196, 146, 52, 0.78);
  box-shadow: 0 22px 40px -24px rgba(146, 96, 10, 0.55);
}

.cover {
  position: relative;
  overflow: hidden;
  background: #f5ece3;
}

.cover img {
  transition: transform 0.5s;
}

.note-card:hover .cover img {
  transform: scale(1.05);
}

.video-badge {
  position: absolute;
  right: 8px;
  top: 8px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 8px;
  border-radius: 999px;
  background: rgba(36, 26, 20, 0.75);
  color: #fff;
  font-size: 13px;
}

/* 创作者笔记的左上角认证徽章：金色印章 + 对勾，缩略图下也能一眼认出 */
.verify-badge {
  position: absolute;
  left: 0;
  top: 0;
  z-index: 2;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 24px;
  padding: 0 8px;
  border-radius: 0 0 10px 0;
  background: linear-gradient(135deg, #fff6d8 0%, #f6d38c 42%, #dfa94c 100%);
  border-right: 1px solid rgba(255, 255, 255, 0.55);
  border-bottom: 1px solid rgba(255, 255, 255, 0.55);
  box-shadow: 4px 5px 12px -9px rgba(74, 46, 8, 0.95), inset 0 1px 0 rgba(255, 255, 255, 0.7);
  color: #4a3010;
  font-size: 12.5px;
  font-weight: 700;
  line-height: 1;
  letter-spacing: 0.6px;
  text-shadow: 0 1px 0 rgba(255, 255, 255, 0.45);
  cursor: inherit;
}

.verify-badge .badge-icon {
  flex: none;
  font-size: 18px;
  color: #6d4712;
  filter: drop-shadow(0 1px 0 rgba(255, 255, 255, 0.35));
}

.shop-line {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 6px;
  height: 18px;
  color: var(--brand);
  font-size: 14px;
}

.shop-line.empty {
  visibility: hidden;
}

.foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 4px;
  margin-top: 10px;
}

.foot .author {
  flex: 1;
  min-width: 0;
  gap: 6px;
}

/* 只截断昵称，角色/认证标签必须完整展示 */
.foot .author .name {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.foot .author .tag-slot,
.foot .author .tag-slot :deep(.role-tag) {
  overflow: visible;
}

.foot .author .creator-tag {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 0 4px;
  border-radius: 999px;
  background: linear-gradient(135deg, #fff8e8, #ffedc9);
  border: 1px solid rgba(196, 146, 52, 0.42);
  color: #92600a;
  font-size: 11px;
  line-height: 16px;
  overflow: visible;
}

.foot .author .creator-tag .seal {
  color: #b07c1d;
}

.foot .author .foodie-tag {
  flex: none;
  padding: 1px 6px;
  border-radius: 999px;
  background: rgba(226, 85, 47, 0.08);
  color: #c25a33;
  font-size: 12px;
  line-height: 16px;
  overflow: visible;
}

.stats {
  flex: none;
  display: flex;
  align-items: center;
  gap: 2px;
}

.stat-btn {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 2px 3px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--muted);
  font-size: 14px;
  font-family: inherit;
  line-height: 1.4;
  cursor: pointer;
  transition: color 0.18s, background-color 0.18s;
}

.stat-btn:hover {
  color: var(--brand);
  background: rgba(226, 85, 47, 0.08);
}

.stat-btn.on {
  background: rgba(226, 85, 47, 0.14);
  color: var(--brand);
  font-weight: 600;
}

.stat-btn.fav.on {
  background: rgba(184, 134, 11, 0.14);
  color: #a8720a;
  font-weight: 600;
}

.stat-btn.share {
  font-size: 13px;
  padding: 2px 2px;
}

.stat-btn .thumb-icon {
  transition: transform 0.2s ease;
}

.stat-btn.on .thumb-icon {
  transform: translateY(-1px) scale(1.06);
}

.foot .author.linkable {
  cursor: pointer;
}

.foot .author.linkable:hover .name {
  color: var(--brand);
}

/* 角色标签是可点击的作者区域的一部分，但不承担跳转，鼠标保持默认箭头 */
.foot .author .tag-slot {
  display: inline-flex;
  cursor: default;
}

.foot .author .tag-slot :deep(.role-tag) {
  padding: 1px 5px;
  font-size: 11.5px;
  cursor: default;
}
</style>
