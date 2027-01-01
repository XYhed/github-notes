<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { categoryApi, filterApi, shopApi } from '@/api'
import ShopCard from '@/components/ShopCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { useStableListHeight } from '@/composables/useStableListHeight'

const route = useRoute()
const loading = ref(true)
const categories = ref([])
const regions = ref([])
const list = ref([])
const total = ref(0)

const priceRanges = ref([
  { label: '30 元以下', min: '', max: '30' },
  { label: '30-60 元', min: '30', max: '60' },
  { label: '60-100 元', min: '60', max: '100' },
  { label: '100 元以上', min: '100', max: '' }
])

const query = reactive({
  current: 1,
  size: 12,
  categoryId: route.query.categoryId || '',
  region: route.query.region || '',
  minPrice: route.query.minPrice || '',
  maxPrice: route.query.maxPrice || '',
  keyword: route.query.keyword || '',
  sort: route.query.sort || 'hot'
})

const activePrice = ref(-1)
const gridRef = ref(null)
const { minHeight: gridMin, measure: measureGrid } = useStableListHeight(gridRef, 925)

async function load() {
  loading.value = true
  try {
    const params = { ...query, page: query.current }
    delete params.current
    if (!params.categoryId) delete params.categoryId
    if (!params.region) delete params.region
    if (!params.minPrice) delete params.minPrice
    if (!params.maxPrice) delete params.maxPrice
    if (!params.keyword) delete params.keyword
    const data = await shopApi.page(params)
    list.value = data.records
    total.value = data.total
    if (data.records.length) measureGrid()
  } finally {
    loading.value = false
  }
}

function pickCategory(id) {
  query.categoryId = query.categoryId === id ? '' : id
  query.current = 1
}

function pickPrice(index) {
  activePrice.value = activePrice.value === index ? -1 : index
  const range = activePrice.value >= 0 ? priceRanges.value[activePrice.value] : { min: '', max: '' }
  query.minPrice = range.min
  query.maxPrice = range.max
  query.current = 1
}

function reset() {
  Object.assign(query, { current: 1, categoryId: '', region: '', minPrice: '', maxPrice: '', keyword: '', sort: 'hot' })
  activePrice.value = -1
}

function doSearch() {
  query.current = 1
  load()
}

watch(() => [query.current, query.size, query.categoryId, query.region, query.minPrice, query.maxPrice, query.sort], load)

onMounted(async () => {
  const [cats, regs, priceOptions, regionOptions] = await Promise.all([
    categoryApi.list(),
    shopApi.regions(),
    filterApi.list('price'),
    filterApi.list('region')
  ])
  categories.value = cats
  regions.value = regionOptions.length ? regionOptions.map((item) => item.label) : regs
  if (priceOptions.length) {
    priceRanges.value = priceOptions.map((item) => {
      const [min, max] = String(item.value).split('-')
      return { label: item.label, min: min || '', max: max || '' }
    })
  }
  load()
})
</script>

<template>
  <div class="page">
    <div class="container">
      <h1 class="page-title display">本地美食店铺</h1>
      <p class="page-sub">按菜系、区域与人均消费筛选，找到此刻最想吃的一家。</p>

      <div class="panel filters">
        <div class="filter-row">
          <span class="label">菜系</span>
          <div class="chip-row">
            <span class="chip" :class="{ active: !query.categoryId }" @click="pickCategory('')">全部</span>
            <span
              v-for="cat in categories"
              :key="cat.id"
              class="chip"
              :class="{ active: String(query.categoryId) === String(cat.id) }"
              @click="pickCategory(cat.id)"
            >
              {{ cat.icon }} {{ cat.name }}
            </span>
          </div>
        </div>

        <div class="filter-row">
          <span class="label">区域</span>
          <div class="chip-row">
            <span class="chip" :class="{ active: !query.region }" @click="query.region = ''; query.current = 1">全部</span>
            <span
              v-for="region in regions"
              :key="region"
              class="chip"
              :class="{ active: query.region === region }"
              @click="query.region = region; query.current = 1"
            >
              {{ region }}
            </span>
          </div>
        </div>

        <div class="filter-row">
          <span class="label">人均</span>
          <div class="chip-row">
            <span class="chip" :class="{ active: activePrice === -1 }" @click="pickPrice(-1)">不限</span>
            <span
              v-for="(range, index) in priceRanges"
              :key="range.label"
              class="chip"
              :class="{ active: activePrice === index }"
              @click="pickPrice(index)"
            >
              {{ range.label }}
            </span>
          </div>
        </div>

        <div class="filter-foot">
          <el-input
            v-model="query.keyword"
            class="filter-search"
            placeholder="搜索店铺名称、标签、招牌菜"
            clearable
            style="max-width: 320px"
            @keyup.enter="doSearch"
            @clear="doSearch"
          >
            <template #suffix>
              <button type="button" class="search-btn" title="搜索" @click="doSearch">
                <el-icon><Search /></el-icon>
              </button>
            </template>
          </el-input>
          <div class="sort-group">
            <el-radio-group v-model="query.sort" size="small" @change="query.current = 1">
              <el-radio-button value="hot">人气</el-radio-button>
              <el-radio-button value="score">评分</el-radio-button>
              <el-radio-button value="priceAsc">人均升序</el-radio-button>
              <el-radio-button value="priceDesc">人均降序</el-radio-button>
              <el-radio-button value="latest">最新</el-radio-button>
            </el-radio-group>
            <el-button text @click="reset">重置</el-button>
          </div>
        </div>
      </div>

      <div class="list-area" :class="{ 'is-empty': !loading && !list.length }">
        <div
          ref="gridRef"
          v-loading="loading && !list.length"
          class="shop-grid"
          :class="{ 'is-loading': loading }"
          :style="gridMin && !loading ? { minHeight: gridMin + 'px' } : undefined"
        >
          <ShopCard v-for="shop in list" :key="shop.id" :shop="shop" />
        </div>
        <EmptyState
          v-if="!loading && !list.length"
          icon="Shop"
          title="没有找到符合条件的店铺"
          description="试试放宽菜系、区域或人均筛选，也可以直接搜索店名。"
        >
          <el-button round @click="reset">清除全部筛选</el-button>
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

/* 菜系/区域异步加载时用单行高度占位，避免筛选栏跳动，同时不留下多余空白 */
.filter-row .chip-row {
  min-height: 32px;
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

.search-btn {
  display: inline-grid;
  place-items: center;
  width: 26px;
  height: 26px;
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

.sort-group {
  display: flex;
  align-items: center;
  gap: 8px;
}

.shop-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 18px;
  min-height: 160px;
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

.list-area.is-empty .shop-grid {
  display: none;
}

.shop-grid.is-loading {
  /* 首次进入时占住首屏高度，避免数据到达后页脚与分页突跳 */
  min-height: 925px;
}

@media (max-width: 1000px) {
  .shop-grid.is-loading {
    min-height: 1320px;
  }
}

@media (max-width: 760px) {
  .shop-grid.is-loading {
    min-height: 1200px;
  }
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 28px;
}

@media (max-width: 560px) {
  .shop-grid {
    grid-template-columns: 1fr;
  }
}
</style>
