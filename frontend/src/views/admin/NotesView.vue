<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import MediaPlaceholder from '@/components/MediaPlaceholder.vue'
import RejectDialog from '@/components/RejectDialog.vue'
import { ElMessageBox } from 'element-plus'
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { useRoute, useRouter } from 'vue-router'
import { adminApi, noteApi } from '@/api'
import { useStableListHeight } from '@/composables/useStableListHeight'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const rows = ref([])
const total = ref(0)
const query = reactive({
  page: 1,
  size: 10,
  keyword: route.query.keyword || '',
  status: route.query.status !== undefined ? Number(route.query.status) : '',
  type: route.query.type !== undefined ? Number(route.query.type) : ''
})
const tableRef = ref(null)
const { minHeight, measure } = useStableListHeight(tableRef, 690)
const statusTab = ref(route.query.status !== undefined ? String(route.query.status) : 'all')

const previewVisible = ref(false)
const previewLoading = ref(false)
const previewNote = ref(null)
const rejectVisible = ref(false)
const rejectRow = ref(null)

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.keyword) params.keyword = query.keyword
    if (query.status !== '') params.status = query.status
    if (query.type !== '') params.type = query.type
    const data = await adminApi.notes(params)
    rows.value = data.records
    total.value = data.total
    measure()
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function editNote(row) {
  router.push(`/admin/notes/${row.id}/edit`)
}

function statusLabel(status) {
  return { 0: '待审核', 1: '已发布', 2: '已驳回', 3: '已下架' }[status] || '未知'
}

function statusType(status) {
  return { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }[status] || 'info'
}

function switchStatusTab(name) {
  query.status = name === 'all' ? '' : Number(name)
  query.page = 1
  load()
}

function syncRow(row, status) {
  row.status = status
}

async function pass(row) {
  await adminApi.onlineNote(row.id)
  syncRow(row, 1)
  showSuccess('已通过并发布')
}

async function offline(row) {
  await adminApi.offlineNote(row.id)
  syncRow(row, 3)
  showSuccess('已下架，前台不再展示')
}

function reject(row) {
  rejectRow.value = row
  rejectVisible.value = true
}

async function confirmReject(remark) {
  const row = rejectRow.value
  await adminApi.auditNote(row.id, { status: 2, auditRemark: remark })
  syncRow(row, 2)
  showSuccess('已驳回')
}

async function openPreview(row) {
  previewVisible.value = true
  previewLoading.value = true
  previewNote.value = null
  try {
    previewNote.value = { ...(await noteApi.detail(row.id)), status: row.status, auditRemark: row.auditRemark }
  } finally {
    previewLoading.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`删除后不可恢复，确定删除「${row.title}」？`, '删除内容', { type: 'warning' })
  await noteApi.remove(row.id)
  showSuccess('已删除')
  load()
}

onMounted(load)

watch(() => route.query.keyword, (value) => {
  const next = value || ''
  if (next === query.keyword) return
  query.keyword = next
  query.page = 1
  load()
})
</script>

<template>
  <div class="panel">
    <el-tabs v-model="statusTab" class="status-tabs" @tab-change="switchStatusTab">
      <el-tab-pane label="全部内容" name="all" />
      <el-tab-pane label="待审核" name="0" />
      <el-tab-pane label="已发布" name="1" />
      <el-tab-pane label="已驳回" name="2" />
      <el-tab-pane label="已下架" name="3" />
    </el-tabs>
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索标题 / 标签 / 作者" clearable style="width: 240px" @keyup.enter="search" />
      <el-select v-model="query.type" placeholder="全部类型" clearable style="width: 130px" @change="search">
        <el-option label="图文笔记" :value="1" />
        <el-option label="短视频" :value="2" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <span class="muted" style="margin-left: auto">共 {{ total }} 篇内容</span>
    </div>

    <div ref="tableRef" :style="minHeight ? { minHeight: minHeight + 'px' } : undefined">
    <el-table v-loading="loading && !rows.length" :data="rows" stripe :style="minHeight ? { minHeight: minHeight + 'px' } : null">
      <el-table-column label="内容" min-width="300">
        <template #default="{ row }">
          <div class="note-cell" @click="openPreview(row)">
            <img v-if="row.cover" :src="row.cover" alt="cover" />
            <MediaPlaceholder v-else compact text="暂无实图" />
            <div>
              <strong>{{ row.title }}</strong>
              <div class="muted">
                {{ row.author?.nickname || '未知作者' }}
                · {{ row.type === 2 ? '短视频' : '图文' }}
              </div>
            </div>
          </div>
        </template>
      </el-table-column>
        <el-table-column label="关联店铺" width="130">
        <template #default="{ row }">{{ row.shopName || '—' }}</template>
      </el-table-column>
        <el-table-column label="数据" width="130">
        <template #default="{ row }">
          <span class="muted">{{ row.viewCount }} 浏览 · {{ row.likeCount }} 赞</span>
        </template>
      </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="170" />
        <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" effect="plain">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <div class="ops">
            <el-button v-if="row.status === 0" text type="success" @click="pass(row)">通过</el-button>
            <el-button v-if="row.status === 0" text type="warning" @click="reject(row)">驳回</el-button>
            <el-button v-if="row.status === 1" text type="warning" @click="offline(row)">下架</el-button>
            <el-button v-if="row.status === 3" text type="success" @click="pass(row)">上架</el-button>
            <el-button text type="primary" @click="openPreview(row)">查看</el-button>
            <el-button text type="primary" @click="editNote(row)">编辑</el-button>
            <el-button text type="danger" @click="remove(row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
    </div>

    <div class="pager">
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" background layout="prev, pager, next, total" :total="total" @current-change="load" />
    </div>

    <el-dialog v-model="previewVisible" :title="previewNote?.title || '内容预览'" width="680px" top="8vh">
      <div v-loading="previewLoading" class="preview">
        <template v-if="previewNote">
          <div class="preview-meta muted">
            {{ previewNote.author?.nickname || '未知作者' }} · {{ previewNote.createTime }} ·
            {{ previewNote.shopName || '未关联店铺' }} · {{ previewNote.type === 2 ? '短视频' : '图文' }}
          </div>
          <img v-if="previewNote.cover" :src="previewNote.cover" alt="cover" class="preview-cover" />
          <p class="preview-text">{{ previewNote.content }}</p>
          <div v-if="previewNote.tags?.length" class="preview-tags">
            <el-tag v-for="tag in previewNote.tags" :key="tag" size="small" effect="plain">{{ tag }}</el-tag>
          </div>
          <div v-if="previewNote.status === 2 || previewNote.status === 3" class="preview-reason">
            <strong>{{ previewNote.status === 3 ? '下架原因' : '驳回原因' }}：</strong>
            {{ previewNote.auditRemark || '未填写' }}
          </div>
        </template>
      </div>
      <template #footer>
        <el-button @click="previewVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <RejectDialog
      v-model="rejectVisible"
      title="驳回内容"
      tip="请填写驳回原因，作者可在“我的笔记”中看到该意见"
      default-reason="内容真实性不足，请补充到店体验与实拍后再提交"
      @confirm="confirmReject"
    />
  </div>
</template>

<style scoped>
.status-tabs {
  margin-bottom: 4px;
}

.status-tabs :deep(.el-tabs__header) {
  margin-bottom: 14px;
}

.status-tabs :deep(.el-tabs__item) {
  font-size: 16px;
  height: 46px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.note-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  height: 48px;
}

:deep(.el-table__body td.el-table__cell) {
  height: 64px;
}

.note-cell > div {
  min-width: 0;
}

.note-cell strong {
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
  line-height: 1.6;
}

.note-cell img {
  flex-shrink: 0;
  width: 64px;
  height: 36px;
  border-radius: 8px;
  object-fit: cover;
}

.note-cell .muted {
  font-size: 14px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}

.ops {
  display: flex;
  align-items: center;
  flex-wrap: nowrap;
  gap: 2px;
}

.ops :deep(.el-button) {
  margin-left: 0;
  padding: 4px 6px;
}

.preview-meta {
  font-size: 14px;
}

.preview-cover {
  width: 100%;
  max-height: 300px;
  object-fit: cover;
  border-radius: 12px;
  margin: 12px 0;
}

.preview-text {
  margin: 12px 0 0;
  font-size: 16px;
  line-height: 1.9;
  white-space: pre-wrap;
  color: var(--ink);
  max-height: 320px;
  overflow: auto;
}

.preview-tags {
  display: flex;
  gap: 8px;
  margin-top: 12px;
  flex-wrap: wrap;
}

.preview-reason {
  margin-top: 16px;
  padding: 10px 14px;
  border-left: 3px solid var(--brand);
  border-radius: 6px;
  background: #fff7f2;
  color: var(--ink);
  font-size: 14px;
  line-height: 1.7;
}
</style>
