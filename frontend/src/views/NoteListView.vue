<template>
  <div class="page">
    <div class="container">
      <h1 class="page-title display">探店笔记</h1>
      <p class="page-sub">真实的图文与短视频记录，帮你判断这家店值不值得去。</p>

      <div class="panel filters">
        <div class="filter-row">
          <span class="label">类型</span>
          <div class="chip-row">
            <span class="chip" :class="{ active: !query.type }" @click="switchType('')">全部</span>
            <span class="chip" :class="{ active: query.type === 1 }" @click="switchType(1)">图文</span>
            <span class="chip" :class="{ active: query.type === 2 }" @click="switchType(2)">短视频</span>
            <span v-if="query.shopId" class="shop-filter">
              <el-icon><Shop /></el-icon>
              {{ query.keyword || '当前店铺' }}
              <button type="button" title="清除店铺筛选" @click="clearShop">
                <el-icon><Close /></el-icon>
              </button>
            </span>
          </div>
        </div>

        <div class="filter-foot">
          <el-input
            v-model="query.keyword"
            class="filter-search"
            placeholder="搜索笔记标题或标签"
            clearable
            style="max-width: 320px"
            @keyup.enter="search"
            @clear="search"
          >
            <template #suffix>
              <button type="button" class="search-btn" title="搜索" @click="search">
                <el-icon><Search /></el-icon>
              </button>
            </template>
          </el-input>
          <div class="sort-group">
            <el-radio-group v-model="query.sort" size="small" @change="query.current = 1">
              <el-radio-button value="latest">最新发布</el-radio-button>
              <el-radio-button value="hot">最热</el-radio-button>
            </el-radio-group>
            <el-button text @click="resetFilters">重置</el-button>
          </div>
        </div>
      </div>

      <div class="list-area" :class="{ 'is-empty': !loading && !list.length }">
        <div
          ref="gridRef"
          v-loading="loading && !list.length"
          class="note-grid"
          :class="{ 'is-loading': loading }"
          :style="gridMin && !loading ? { minHeight: gridMin + 'px' } : undefined"
        >
        <NoteCard v-for="note in list" :key="note.id" :note="note" hide-badge />
        </div>
        <EmptyState
          v-if="!loading && !list.length"
          icon="Notebook"
          :title="query.shopId ? '这家店还没有公开的探店笔记' : '没有找到相关探店笔记'"
          :description="query.shopId ? '换个店铺看看，或者成为第一个记录它的人。' : '换个关键词或切换上方分类再试试。'"
        >
          <router-link to="/notes/new" class="empty-action">去发布一篇</router-link>
        </EmptyState>
      </div>

      <div v-if="total" class="pager">
        <el-pagination
          v-model:current-page="query.current"
          v-model:page-size="query.size"
          background
          layout="prev, pager, next, total"
          :total="total"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { noteApi } from '@/api'
import NoteCard from '@/components/NoteCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { useStableListHeight } from '@/composables/useStableListHeight'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const gridRef = ref(null)
const { minHeight: gridMin, measure: measureGrid } = useStableListHeight(gridRef, 914)
const list = ref([])
const total = ref(0)

const query = reactive({
  current: 1,
  size: 12,
  type: route.query.type || '',
  sort: route.query.sort || 'latest',
  keyword: route.query.keyword || '',
  shopId: route.query.shopId || '',
  userId: route.query.userId || ''
})

async function load() {
  loading.value = true
  try {
    const params = { ...query, page: query.current }
    delete params.current
    if (!params.type) delete params.type
    if (!params.shopId) delete params.shopId
    if (!params.userId) delete params.userId
    // 店铺筛选时使用 shopId 精确匹配，搜索框只负责展示店铺名
    if (params.shopId) delete params.keyword
    if (!params.keyword) delete params.keyword
    const data = await noteApi.page(params)
    list.value = data.records
    total.value = data.total
    if (data.records.length) measureGrid()
  } finally {
    loading.value = false
  }
}

function syncUrl() {
  router.replace({
    name: 'notes',
    query: {
      ...(query.keyword && !query.shopId ? { keyword: query.keyword } : {}),
      ...(query.shopId ? { shopId: query.shopId, keyword: query.keyword } : {}),
      ...(query.type !== '' ? { type: query.type } : {}),
      ...(query.userId ? { userId: query.userId } : {})
    }
  })
}

function search() {
  query.shopId = ''
  query.current = 1
  syncUrl()
  load()
}

function clearShop() {
  query.shopId = ''
  query.keyword = ''
  query.current = 1
  syncUrl()
  load()
}

function switchType(type) {
  query.type = type
  query.current = 1
}

function resetFilters() {
  Object.assign(query, { current: 1, type: '', sort: 'latest', keyword: '', shopId: '' })
  syncUrl()
  load()
}

watch(() => [query.current, query.size, query.sort, query.type, query.shopId], load)

onMounted(load)
</script>

<style scoped>
.filters {
  padding: 18px 20px;
  margin-bottom: 22px;
}

.filter-row {
  display: flex;
  gap: 14px;
  padding: 7px 0;
  align-items: flex-start;
}

.filter-row .chip-row {
  min-height: 32px;
  align-items: center;
}

.filter-row .label {
  flex: 0 0 40px;
  color: var(--muted);
  font-size: 15px;
  padding-top: 7px;
}

.filter-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding-top: 10px;
  margin-top: 4px;
  border-top: 1px dashed var(--line);
  flex-wrap: wrap;
}

.filter-search :deep(.el-input__wrapper) {
  padding-right: 6px;
}

.sort-group {
  display: flex;
  align-items: center;
  gap: 8px;
}

.sort-group :deep(.el-radio-button__inner) {
  min-width: 96px;
  text-align: center;
}

.search-btn {
  display: inline-grid;
  place-items: center;
  width: 26px;
  height: 26px;
  margin-right: -4px;
  border: none;
  border-radius: 8px;
  background: rgba(226, 85, 47, 0.1);
  color: var(--brand);
  cursor: pointer;
  transition: background-color 0.18s;
}

.search-btn:hover {
  background: rgba(226, 85, 47, 0.2);
}

.shop-filter {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 0 6px 0 10px;
  border-radius: 999px;
  background: #fff4ec;
  border: 1px solid rgba(226, 85, 47, 0.22);
  color: var(--brand-deep);
  font-size: 14px;
  line-height: 28px;
}

.shop-filter button {
  display: inline-grid;
  place-items: center;
  width: 20px;
  height: 20px;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: inherit;
  cursor: pointer;
}

.shop-filter button:hover {
  background: rgba(226, 85, 47, 0.16);
}

.empty-action {
  display: inline-flex;
  align-items: center;
  height: 32px;
  padding: 0 16px;
  border-radius: 999px;
  background: var(--brand);
  color: #fff;
  font-size: 14px;
}

.empty-action:hover {
  background: var(--brand-deep);
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

/* 搜不到结果时：让空状态在筛选区以下的剩余屏幕高度里垂直居中 */
.page {
  display: flex;
  flex-direction: column;
  min-height: calc(100vh - 94px);
}

.page > .container {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.list-area {
  display: flex;
  flex-direction: column;
}

.list-area.is-empty {
  flex: 1;
  justify-content: center;
}

.list-area.is-empty .note-grid {
  display: none;
}

.note-grid.is-loading {
  /* 首次进入时占住首屏高度，避免数据到达后页脚与分页突跳 */
  min-height: 914px;
}

@media (max-width: 1000px) {
  .note-grid.is-loading {
    min-height: 1300px;
  }
}

@media (max-width: 760px) {
  .note-grid.is-loading {
    min-height: 1200px;
  }
}

@media (max-width: 640px) {
  .filter-row .label {
    flex-basis: 34px;
  }
}
</style>
