<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { statsApi, shopApi, noteApi, userApi } from '@/api'
import ShopCard from '@/components/ShopCard.vue'
import NoteCard from '@/components/NoteCard.vue'
import { SUGGESTION_POOL, suggestState } from '@/utils/suggest'

const router = useRouter()
const loading = ref(true)
const data = ref({ hotShops: [], hotNotes: [] })
const keyword = ref('')
const suggestIndex = ref(suggestState.index)
const creators = ref([])
let suggestTimer = null

const suggestWord = computed(() => SUGGESTION_POOL[suggestIndex.value % SUGGESTION_POOL.length])
const searchPlaceholder = computed(() => `想吃什么？试试「${suggestWord.value}」`)

onMounted(async () => {
  try {
    const [home, shops, notes, creatorList] = await Promise.all([
      statsApi.home(),
      shopApi.hot(8),
      noteApi.recommend(8),
      userApi.creators(6)
    ])
    data.value = {
      ...home,
      hotShops: shops || [],
      hotNotes: notes || []
    }
    creators.value = creatorList || []
  } finally {
    loading.value = false
  }
  suggestTimer = setInterval(() => {
    suggestIndex.value = (suggestIndex.value + 1) % SUGGESTION_POOL.length
    suggestState.index = suggestIndex.value
  }, 10000)
})

onUnmounted(() => {
  clearInterval(suggestTimer)
  suggestState.index = suggestIndex.value
})

function goSearch() {
  const value = keyword.value.trim()
  // 输入框为空时，直接搜索当前轮播推荐的内容
  if (!value) {
    keyword.value = suggestWord.value
    return router.push({ name: 'search', query: { keyword: suggestWord.value } })
  }
  router.push({ name: 'search', query: { keyword: value } })
}

function scrollToCreators() {
  document.getElementById('creators')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}
</script>

<template>
  <div class="page home">
    <div class="container">
      <section class="hero fade-in">
        <span class="tag" style="background: rgba(255, 255, 255, 0.16); color: #ffd9a8">
          城市味觉地图 · 本地特色小店
        </span>
        <h1 class="display">钻进街巷，<br />找到值得专程一去的味道</h1>
        <p>
          汇集本地特色美食店铺、真实探店笔记与食客点评。看人均、看菜系、看营业时间，
          跟着本地人的脚步，把一座城市吃明白。
        </p>
        <div class="hero-search">
          <el-input
            v-model="keyword"
            size="large"
            :placeholder="searchPlaceholder"
            @keyup.enter="goSearch"
          />
          <el-button type="primary" size="large" @click="goSearch">开始探店</el-button>
        </div>
        <div class="hero-stats">
          <router-link to="/shops"><strong>{{ data.shopCount || 0 }}</strong><span>本地店铺</span></router-link>
          <router-link to="/notes"><strong>{{ data.noteCount || 0 }}</strong><span>探店笔记</span></router-link>
          <a href="#creators" @click.prevent="scrollToCreators"><strong>{{ data.creatorCount || 0 }}</strong><span>认证创作者</span></a>
          <div><strong>{{ data.totalViews || 0 }}</strong><span>累计浏览</span></div>
          <div><strong>{{ data.likeCount || 0 }}</strong><span>累计点赞</span></div>
        </div>
      </section>

      <div class="section-head">
        <div>
          <h2 class="display">本地热门店铺</h2>
          <div class="sub">Popular Local Eateries</div>
        </div>
        <router-link to="/shops" class="link-more">全部店铺 →</router-link>
      </div>
      <div v-loading="loading" class="shop-grid" :class="{ 'is-loading': loading }">
        <ShopCard v-for="shop in data.hotShops" :key="shop.id" :shop="shop" />
      </div>

      <div class="section-head">
        <div>
          <h2 class="display">最新探店笔记</h2>
          <div class="sub">Fresh Food Stories</div>
        </div>
        <router-link to="/notes" class="link-more">更多笔记 →</router-link>
      </div>
      <div v-loading="loading" class="note-grid home-notes" :class="{ 'is-loading': loading }">
        <NoteCard v-for="note in data.hotNotes" :key="note.id" :note="note" />
      </div>

      <section id="creators" class="creators-block">
        <div class="section-head">
          <div>
            <h2 class="display">认证创作者</h2>
            <div class="sub">Certified Local Food Writers</div>
          </div>
          <router-link to="/notes" class="link-more">看他们的笔记 →</router-link>
        </div>
        <div class="creator-grid">
          <router-link
            v-for="creator in creators"
            :key="creator.id"
            :to="`/users/${creator.id}`"
            class="creator-cell"
          >
            <img :src="creator.avatar || '/images/avatars/avatar-1.jpg'" :alt="creator.nickname" />
            <div class="creator-info">
              <div class="creator-line">
                <strong>{{ creator.nickname }}</strong>
              </div>
              <p class="line-clamp-1">{{ creator.bio || '爱写本地探店笔记的认证创作者' }}</p>
              <span class="creator-meta">{{ creator.noteCount || 0 }} 篇笔记 · {{ creator.likeCount || 0 }} 赞</span>
            </div>
          </router-link>
        </div>
      </section>

      <section class="creator-band">
        <div>
          <h2 class="display">想把私藏小店分享给更多食客？</h2>
          <p>普通用户可以浏览、收藏、点赞，并在店铺和笔记下留言评价；申请成为探店创作者后即可发布探店笔记，还能获得平台认证标识与更多曝光。</p>
        </div>
        <div class="band-actions">
          <el-button type="primary" size="large" round @click="router.push('/notes/new')">发布探店</el-button>
          <el-button size="large" round plain @click="router.push('/creator')">申请创作者</el-button>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.home {
  padding-top: 24px;
}

.shop-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
  min-height: 120px;
}

.shop-grid.is-loading {
  min-height: 610px;
}

.note-grid.home-notes.is-loading {
  min-height: 603px;
}

.creator-band {
  margin-top: 48px;
  padding: 34px 38px;
  border-radius: 20px;
  background: linear-gradient(110deg, #fff4ea, #ffe2d2);
  border: 1px solid #ffd7c2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.creator-band h2 {
  margin: 0 0 8px;
  font-size: 26px;
}

.creator-band p {
  margin: 0;
  color: var(--ink-2);
  max-width: 520px;
  line-height: 1.8;
  font-size: 16px;
}

.creators-block {
  margin-top: 34px;
  scroll-margin-top: 84px;
}

.creator-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.creator-cell {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 18px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: #fff;
  color: inherit;
  box-shadow: 0 10px 24px -22px rgba(78, 47, 25, 0.5);
  transition: transform 0.25s, box-shadow 0.25s, border-color 0.25s;
}

.creator-cell:hover {
  transform: translateY(-4px);
  border-color: #f1cdb2;
  box-shadow: var(--shadow);
}

.creator-cell img {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  object-fit: cover;
  flex: none;
}

.creator-info {
  min-width: 0;
  flex: 1;
}

.creator-line {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 2px;
}

.creator-line strong {
  font-size: 16px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.creator-info p {
  margin: 0 0 4px;
  color: var(--muted);
  font-size: 13px;
}

.creator-meta {
  color: var(--brand);
  font-size: 13px;
}

@media (max-width: 1000px) {
  .home-notes > * {
    width: calc((100% - 18px) / 2);
  }
}

@media (max-width: 760px) {
  .home-notes > * {
    width: calc((100% - 14px) / 2);
  }
}

@media (max-width: 960px) {
  .shop-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .creator-band {
    flex-direction: column;
    align-items: flex-start;
  }
  .creator-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .home-notes > * {
    width: 100%;
  }
  .shop-grid {
    grid-template-columns: 1fr;
  }
  .creator-band {
    padding: 26px 22px;
  }
  .creator-grid {
    grid-template-columns: 1fr;
  }
}
</style>
