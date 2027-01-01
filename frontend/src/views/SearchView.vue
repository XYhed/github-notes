<script setup>
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { searchApi } from '@/api'
import { SUGGESTION_POOL } from '@/utils/suggest'
import ShopCard from '@/components/ShopCard.vue'
import NoteCard from '@/components/NoteCard.vue'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const keyword = ref(route.query.keyword || '')
const tab = ref('shops')
const shops = ref([])
const shopTotal = ref(0)
const notes = ref([])
const noteTotal = ref(0)
const page = reactive({ current: 1, size: 12 })
const sort = ref('hot')
const sortOptions = [
  { key: 'hot', label: '综合排序' },
  { key: 'score', label: '评分优先' },
  { key: 'priceAsc', label: '人均最低' },
  { key: 'priceDesc', label: '人均最高' }
]
const fallbackWords = ['火锅', '小面', '冰粉', '夜宵', '解辣', '串串']
const suggestIndex = ref(0)
let suggestTimer = null

const typeLabel = { shop: '店铺', category: '菜系', note: '笔记', tag: '标签' }
const suggestList = ref([])
const suggestOpen = ref(false)
const activeIndex = ref(-1)
let searchSuggestTimer = null
let blurTimer = null

const suggestions = computed(() => SUGGESTION_POOL)

const suggestWord = computed(() => suggestions.value[suggestIndex.value % suggestions.value.length] || '')
const placeholder = computed(() =>
  suggestWord.value ? `试试搜索「${suggestWord.value}」` : '输入店铺名、菜系、区域或笔记关键词'
)

async function load() {
  if (!keyword.value.trim()) {
    shops.value = []
    notes.value = []
    shopTotal.value = 0
    noteTotal.value = 0
    return
  }
  loading.value = true
  try {
    const data = await searchApi.search({
      keyword: keyword.value.trim(),
      page: page.current,
      size: page.size,
      sort: sort.value
    })
    shops.value = data.shops.records
    shopTotal.value = data.shops.total
    notes.value = data.notes.records
    noteTotal.value = data.notes.total
  } finally {
    loading.value = false
  }
}

function submit() {
  // 输入框为空时，直接搜索当前轮播推荐的内容
  if (!keyword.value.trim() && suggestWord.value) {
    keyword.value = suggestWord.value
  }
  page.current = 1
  router.replace({ name: 'search', query: keyword.value.trim() ? { keyword: keyword.value.trim() } : {} })
  suggestOpen.value = false
  activeIndex.value = -1
  load()
}

function pick(word) {
  keyword.value = word
  submit()
}

function onKeywordInput(value) {
  activeIndex.value = -1
  clearTimeout(searchSuggestTimer)
  const query = (value || '').trim()
  if (!query) {
    suggestList.value = []
    suggestOpen.value = false
    return
  }
  searchSuggestTimer = setTimeout(async () => {
    try {
      suggestList.value = (await searchApi.suggest(query)) || []
      suggestOpen.value = suggestList.value.length > 0
    } catch (e) {
      suggestList.value = []
      suggestOpen.value = false
    }
  }, 180)
}

function openSuggest() {
  clearTimeout(blurTimer)
  if (!keyword.value.trim()) return
  if (suggestList.value.length) {
    suggestOpen.value = true
  } else {
    onKeywordInput(keyword.value)
  }
}

function closeSuggest() {
  blurTimer = setTimeout(() => {
    suggestOpen.value = false
    activeIndex.value = -1
  }, 160)
}

function pickSuggest(item) {
  if (item.type === 'shop' && item.id) {
    suggestOpen.value = false
    activeIndex.value = -1
    router.push({ name: 'shop-detail', params: { id: item.id } })
    return
  }
  if (item.type === 'note' && item.id) {
    suggestOpen.value = false
    activeIndex.value = -1
    router.push({ name: 'note-detail', params: { id: item.id } })
    return
  }
  keyword.value = item.text
  suggestOpen.value = false
  activeIndex.value = -1
  submit()
}

function onSearchKeydown(event) {
  if (!suggestOpen.value || !suggestList.value.length) return
  if (event.key === 'ArrowDown') {
    event.preventDefault()
    activeIndex.value = (activeIndex.value + 1) % suggestList.value.length
  } else if (event.key === 'ArrowUp') {
    event.preventDefault()
    activeIndex.value = activeIndex.value <= 0 ? suggestList.value.length - 1 : activeIndex.value - 1
  } else if (event.key === 'Enter' && activeIndex.value >= 0) {
    event.preventDefault()
    pickSuggest(suggestList.value[activeIndex.value])
  } else if (event.key === 'Escape') {
    suggestOpen.value = false
    activeIndex.value = -1
  }
}

watch(() => page.current, load)

watch(sort, () => {
  page.current = 1
  load()
})

onMounted(() => {
  load()
  suggestTimer = setInterval(() => {
    suggestIndex.value = (suggestIndex.value + 1) % suggestions.value.length
  }, 10000)
})

onUnmounted(() => clearInterval(suggestTimer))
</script>

<template>
  <div class="page">
    <div class="container">
      <div class="search-hero">
        <h1 class="display">今天想吃点什么？</h1>
        <div class="search-wrap">
          <div class="search-line">
            <el-input
              v-model="keyword"
              size="large"
              :placeholder="placeholder"
              clearable
              @input="onKeywordInput"
              @focus="openSuggest"
              @blur="closeSuggest"
              @keydown="onSearchKeydown"
              @keyup.enter="submit"
            >
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-button type="primary" size="large" @click="submit">搜索</el-button>
          </div>
          <transition name="fade">
            <ul v-if="suggestOpen && suggestList.length" class="suggest-panel">
              <li
                v-for="(item, index) in suggestList"
                :key="item.type + item.text"
                :class="{ active: index === activeIndex }"
                @mousedown.prevent="pickSuggest(item)"
              >
                <span class="suggest-type">{{ typeLabel[item.type] || '搜索' }}</span>
                <span class="suggest-text">{{ item.text }}</span>
                <el-icon class="suggest-arrow"><ArrowRight /></el-icon>
              </li>
            </ul>
          </transition>
        </div>
      </div>

      <div v-loading="loading && !shops.length && !notes.length">
        <el-tabs v-model="tab">
          <el-tab-pane :label="`店铺 (${shopTotal})`" name="shops">
            <div v-if="keyword.trim() && shopTotal" class="sort-row">
              <button
                v-for="option in sortOptions"
                :key="option.key"
                class="sort-chip"
                :class="{ active: sort === option.key }"
                @click="sort = option.key"
              >
                {{ option.label }}
              </button>
            </div>
            <div v-if="shops.length" class="shop-grid">
              <ShopCard v-for="shop in shops" :key="shop.id" :shop="shop" />
            </div>
            <EmptyState
              v-else
              icon="Shop"
              title="没有匹配的店铺"
              description="换个店名、菜系或区域关键词试试。"
            />
          </el-tab-pane>
          <el-tab-pane :label="`探店笔记 (${noteTotal})`" name="notes">
            <div v-if="notes.length" class="note-grid">
              <NoteCard v-for="note in notes" :key="note.id" :note="note" />
            </div>
            <EmptyState
              v-else
              icon="Notebook"
              title="没有匹配的探店笔记"
              description="换个关键词试试，或去笔记列表逛逛。"
            />
          </el-tab-pane>
        </el-tabs>

        <div v-if="tab === 'shops' ? shopTotal : noteTotal" class="pager">
          <el-pagination
            v-model:current-page="page.current"
            v-model:page-size="page.size"
            background
            layout="prev, pager, next, total"
            :total="tab === 'shops' ? shopTotal : noteTotal"
          />
        </div>

        <div v-if="keyword.trim() && !loading && !shopTotal && !noteTotal" class="fallback-tips">
          <span class="muted">换个词试试：</span>
          <a v-for="word in fallbackWords" :key="word" @click="pick(word)">{{ word }}</a>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.search-hero {
  padding: 22px 0 8px;
}

.search-hero h1 {
  font-size: 30px;
  margin: 0 0 16px;
}

.search-line {
  display: flex;
  gap: 10px;
}

.sort-row {
  display: flex;
  gap: 8px;
  margin: 4px 0 16px;
}

.sort-chip {
  padding: 5px 14px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--ink-2);
  font-size: 14px;
  cursor: pointer;
  transition: all 0.18s;
}

.sort-chip:hover {
  color: var(--brand);
  border-color: #f3c3a4;
}

.sort-chip.active {
  background: #fdeee6;
  border-color: #f3b98f;
  color: var(--brand);
}

.fallback-tips {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  margin-top: -10px;
  padding-bottom: 20px;
  font-size: 15px;
}

.fallback-tips .muted {
  color: var(--ink-2);
}

.fallback-tips a {
  color: var(--brand);
  cursor: pointer;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.search-wrap {
  position: relative;
  max-width: 640px;
}

.suggest-panel {
  position: absolute;
  left: 0;
  right: 0;
  top: calc(100% + 6px);
  z-index: 20;
  margin: 0;
  padding: 6px;
  list-style: none;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 12px;
  box-shadow: 0 18px 40px -24px rgba(84, 44, 24, 0.45);
}

.suggest-panel li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.15s;
}

.suggest-panel li:hover,
.suggest-panel li.active {
  background: #fdf1e7;
}

.suggest-type {
  flex: none;
  padding: 1px 7px;
  border-radius: 999px;
  background: #f6efe9;
  color: var(--ink-2);
  font-size: 12px;
}

.suggest-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: var(--ink);
  font-size: 15px;
}

.suggest-arrow {
  flex: none;
  color: #c8b8ac;
  font-size: 13px;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.35s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.shop-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

@media (max-width: 960px) {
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
