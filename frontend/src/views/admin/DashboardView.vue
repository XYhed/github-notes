<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { adminApi } from '@/api'

const loading = ref(true)
const data = ref({ trend: [], categories: [], topShops: [], topNotes: [] })
const trendRef = ref()
const categoryRef = ref()
let trendChart = null
let categoryChart = null

const cards = [
  { key: 'userCount', label: '注册用户', icon: 'User', color: '#e2552f', to: '/admin/users' },
  { key: 'creatorCount', label: '认证创作者', icon: 'Stamp', color: '#f59e0b', to: '/admin/users?role=CREATOR' },
  { key: 'shopCount', label: '在营店铺', icon: 'Shop', color: '#2f9e6e', to: '/admin/shops' },
  { key: 'noteCount', label: '已发布笔记', icon: 'Document', color: '#3b82f6', to: '/admin/notes?status=1' },
  { key: 'commentCount', label: '有效评论', icon: 'ChatDotRound', color: '#8b5cf6', to: '/admin/comments?status=1' },
  { key: 'shareCount', label: '累计分享', icon: 'Share', color: '#14b8a6', to: '' },
  { key: 'totalViews', label: '累计浏览', icon: 'View', color: '#0ea5e9', to: '' },
  { key: 'likeCount', label: '累计点赞', icon: 'Star', color: '#f43f5e', to: '' },
  { key: 'favoriteCount', label: '累计收藏', icon: 'CollectionTag', color: '#8b5cf6', to: '' }
]

function renderTrend() {
  trendChart = echarts.init(trendRef.value)
  trendChart.setOption({
    grid: { left: 40, right: 20, top: 36, bottom: 28 },
    tooltip: { trigger: 'axis' },
    legend: { data: ['新增用户', '新增笔记', '新增评论'], right: 0, top: 0, icon: 'roundRect', itemWidth: 10, itemHeight: 10 },
    xAxis: { type: 'category', boundaryGap: false, data: data.value.trend.map((item) => item.date), axisLine: { lineStyle: { color: '#e8d9cb' } }, axisLabel: { color: '#8a7466' } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3e8dd' } }, axisLabel: { color: '#8a7466' } },
    series: [
      { name: '新增用户', type: 'line', smooth: true, data: data.value.trend.map((item) => item.users), itemStyle: { color: '#e2552f' }, areaStyle: { color: 'rgba(226,85,47,.12)' } },
      { name: '新增笔记', type: 'line', smooth: true, data: data.value.trend.map((item) => item.notes), itemStyle: { color: '#f59e0b' } },
      { name: '新增评论', type: 'line', smooth: true, data: data.value.trend.map((item) => item.comments), itemStyle: { color: '#3b82f6' } }
    ]
  })
}

function renderCategory() {
  categoryChart = echarts.init(categoryRef.value)
  const rows = [...data.value.categories].slice(0, 8)
  categoryChart.setOption({
    grid: { left: 80, right: 30, top: 10, bottom: 20 },
    tooltip: {},
    xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f3e8dd' } }, axisLabel: { color: '#8a7466' } },
    yAxis: { type: 'category', data: rows.map((item) => item.name), axisLine: { show: false }, axisTick: { show: false }, axisLabel: { color: '#4a382c' } },
    series: [
      {
        type: 'bar',
        data: rows.map((item) => item.total),
        barWidth: 14,
        itemStyle: {
          borderRadius: [0, 8, 8, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#f59e0b' },
            { offset: 1, color: '#e2552f' }
          ])
        }
      }
    ]
  })
}

function resize() {
  trendChart?.resize()
  categoryChart?.resize()
}

onMounted(async () => {
  try {
    data.value = await adminApi.stats(7)
  } finally {
    loading.value = false
  }
  renderTrend()
  renderCategory()
  window.addEventListener('resize', resize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  trendChart?.dispose()
  categoryChart?.dispose()
})
</script>

<template>
  <div v-loading="loading" class="dashboard">
    <div class="todo-row">
      <router-link to="/admin/notes?status=0" class="todo-card">
        <span class="todo-num">{{ data.pendingNotes || 0 }}</span>
        <div>
          <strong>待审核探店内容</strong>
          <small>点击进入探店笔记审核</small>
        </div>
      </router-link>
      <router-link to="/admin/comments?status=0" class="todo-card">
        <span class="todo-num">{{ data.pendingComments || 0 }}</span>
        <div>
          <strong>待审核评论</strong>
          <small>涉嫌违规，等待复核</small>
        </div>
      </router-link>
      <router-link to="/admin/creator-applies" class="todo-card">
        <span class="todo-num">{{ data.pendingApplies || 0 }}</span>
        <div>
          <strong>待审核创作者申请</strong>
          <small>点击进入资质审核</small>
        </div>
      </router-link>
      <div class="todo-card plain">
        <span class="todo-num">{{ data.todayUsers || 0 }}</span>
        <div>
          <strong>今日新增用户</strong>
          <small>今日新增笔记 {{ data.todayNotes || 0 }} 篇</small>
        </div>
      </div>
    </div>

    <div class="stat-grid">
      <component
        :is="card.to ? 'router-link' : 'div'"
        v-for="card in cards"
        :key="card.key"
        :to="card.to || undefined"
        class="stat-card"
        :class="{ clickable: card.to }"
      >
        <div class="icon" :style="{ background: card.color + '18', color: card.color }">
          <el-icon><component :is="card.icon" /></el-icon>
        </div>
        <div>
          <div class="value">{{ data[card.key] ?? 0 }}</div>
          <div class="label">{{ card.label }}</div>
        </div>
      </component>
    </div>

    <div class="chart-grid">
      <div class="panel">
        <h3>近 7 天增长趋势</h3>
        <div ref="trendRef" class="chart"></div>
      </div>
      <div class="panel">
        <h3>菜系店铺分布</h3>
        <div ref="categoryRef" class="chart"></div>
      </div>
    </div>

    <div class="chart-grid lists">
      <div class="panel">
        <h3>热门店铺 TOP 8</h3>
        <div v-for="(shop, index) in data.topShops" :key="shop.id" class="rank-row">
          <router-link :to="`/admin/shops?keyword=${encodeURIComponent(shop.name)}`" class="rank-link" :title="`在店铺管理中查看 ${shop.name}`">
            <span class="rank" :class="{ top: index < 3 }">{{ index + 1 }}</span>
            <span class="rank-name">{{ shop.name }}</span>
            <span class="muted">{{ shop.viewCount }} 浏览</span>
            <span class="score">★ {{ shop.score }}</span>
          </router-link>
        </div>
      </div>
      <div class="panel">
        <h3>热门笔记 TOP 8</h3>
        <div v-for="(note, index) in data.topNotes" :key="note.id" class="rank-row">
        <router-link :to="`/admin/notes?keyword=${encodeURIComponent(note.title)}`" class="rank-link" :title="`在探店笔记中查看《${note.title}》`">
            <span class="rank" :class="{ top: index < 3 }">{{ index + 1 }}</span>
            <span class="rank-name">{{ note.title }}</span>
            <span class="muted">{{ note.viewCount }} 浏览</span>
            <span class="muted">{{ note.likeCount }} 赞</span>
          </router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.todo-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 16px;
  margin-bottom: 18px;
}

.todo-card {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 20px 24px;
  border-radius: 16px;
  background: linear-gradient(120deg, #fff, #fff6ef);
  border: 1px solid var(--line);
  box-shadow: var(--shadow);
}

.todo-num {
  font-size: 40px;
  font-family: 'Songti SC', serif;
  font-weight: 700;
  color: var(--brand);
  line-height: 1;
}

.todo-card strong {
  display: block;
  font-size: 17px;
}

.todo-card small {
  color: var(--muted);
  font-size: 14px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(146px, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 14px;
}

.stat-card.clickable {
  transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
}

.stat-card.clickable:hover {
  transform: translateY(-3px);
  border-color: rgba(226, 85, 47, 0.35);
  box-shadow: 0 18px 32px -24px rgba(74, 56, 44, 0.55);
}

.stat-card .icon {
  width: 36px;
  height: 36px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  font-size: 18px;
}

.stat-card .value {
  font-size: 21px;
  font-weight: 700;
  line-height: 1.1;
}

.stat-card .label {
  font-size: 13px;
  color: var(--muted);
  margin-top: 3px;
  white-space: nowrap;
}

.chart-grid {
  display: grid;
  grid-template-columns: 1.6fr 1fr;
  gap: 16px;
  margin-bottom: 16px;
}

.chart-grid.lists {
  grid-template-columns: 1fr 1fr;
}

.panel {
  padding: 20px 22px;
}

.panel h3 {
  margin: 0 0 8px;
  font-size: 18px;
}

.chart {
  height: 280px;
}

.rank-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px dashed var(--line);
  font-size: 15px;
}

.rank-link {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  color: inherit;
}

.rank-link:hover .rank-name {
  color: var(--brand);
}

.rank {
  width: 22px;
  height: 22px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: #f4ece4;
  color: var(--muted);
  font-size: 14px;
}

.rank.top {
  background: var(--brand);
  color: #fff;
}

.rank-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 1200px) {
  .stat-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .chart-grid {
    grid-template-columns: 1fr;
  }
}
</style>
