<script setup>
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'

import { adminApi, commentApi } from '@/api'
import { useStableListHeight } from '@/composables/useStableListHeight'
import { useRoute, useRouter } from 'vue-router'
import RejectDialog from '@/components/RejectDialog.vue'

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
  targetType: route.query.targetType !== undefined ? Number(route.query.targetType) : ''
})
const tableRef = ref(null)
const { minHeight, measure } = useStableListHeight(tableRef, 680)
const statusTab = ref(route.query.status !== undefined ? String(route.query.status) : 'all')

const previewVisible = ref(false)
const previewRow = ref(null)
const rejectVisible = ref(false)
const rejectRow = ref(null)

function openPreview(row) {
  previewRow.value = row
  previewVisible.value = true
}

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.keyword) params.keyword = query.keyword
    if (query.status !== '') params.status = query.status
    if (query.targetType !== '') params.targetType = query.targetType
    const data = await adminApi.comments(params)
    rows.value = data.records
    measure()
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function switchStatusTab(name) {
  query.status = name === 'all' ? '' : Number(name)
  query.page = 1
  load()
}

async function setStatus(row, next, remark) {
  await adminApi.changeCommentStatus(row.id, next, remark)
  row.status = next
  row.auditRemark = next === 2 ? remark : ''
  showSuccess({ 1: '已通过并展示', 0: '已隐藏', 2: '已驳回' }[next])
}

async function pass(row) {
  await setStatus(row, 1)
}

async function hide(row) {
  await setStatus(row, 0)
}

function reject(row) {
  rejectRow.value = row
  rejectVisible.value = true
}

function goTarget(row) {
  if (!row.targetName) return
  if (row.targetType === 1) {
    router.push({ path: '/admin/shops', query: { keyword: row.targetName } })
  } else {
    router.push({ path: '/admin/notes', query: { keyword: row.targetName } })
  }
}

async function confirmReject(remark) {
  await setStatus(rejectRow.value, 2, remark)
}

async function remove(row) {
  await ElMessageBox.confirm('删除后不可恢复，确定删除该评论？', '删除评论', { type: 'warning' })
  await commentApi.remove(row.id)
  showSuccess('已删除')
  load()
}

onMounted(load)
</script>

<template>
  <div class="panel">
    <el-tabs v-model="statusTab" class="status-tabs" @tab-change="switchStatusTab">
      <el-tab-pane label="全部评论" name="all" />
      <el-tab-pane label="待审核" name="0" />
      <el-tab-pane label="展示中" name="1" />
      <el-tab-pane label="已驳回" name="2" />
    </el-tabs>
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索评论内容 / 用户" clearable style="width: 240px" @keyup.enter="search" />
      <el-select v-model="query.targetType" placeholder="全部类型" clearable style="width: 130px" @change="search">
        <el-option label="店铺评价" :value="1" />
        <el-option label="笔记留言" :value="2" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <span class="muted" style="margin-left: auto">共 {{ total }} 条评论</span>
    </div>

    <div ref="tableRef" :style="minHeight ? { minHeight: minHeight + 'px' } : undefined">
    <el-table v-loading="loading && !rows.length" :data="rows" stripe :style="minHeight ? { minHeight: minHeight + 'px' } : null">
      <el-table-column label="用户" width="140">
        <template #default="{ row }">
        <router-link v-if="row.user" class="user-cell user-link" :to="{ path: `/admin/users/${row.user.id}/content`, query: { from: 'comments', status: route.query.status || '' } }" :title="`查看 ${row.user.nickname} 的笔记与评论`">
            <img :src="row.user?.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
            <span>{{ row.user?.nickname || '匿名' }}</span>
          </router-link>
          <div v-else class="user-cell">
            <img src="/images/avatars/avatar-1.jpg" alt="avatar" />
            <span>匿名</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="评论内容" min-width="200">
        <template #default="{ row }">
          <div class="content-cell" @click="openPreview(row)">
            <div class="content">{{ row.content }}</div>
            <div v-if="row.replyUser" class="muted">回复 @{{ row.replyUser.nickname }}</div>
          </div>
        </template>
      </el-table-column>
    <el-table-column label="对象" width="170">
      <template #default="{ row }">
        <div class="target-cell">
          <el-tag size="small" effect="plain" :type="row.targetType === 1 ? 'warning' : 'success'">
            {{ row.targetType === 1 ? '店铺' : '笔记' }}
          </el-tag>
          <a
            v-if="row.targetName"
            class="target-name target-link"
            :title="`查看「${row.targetName}」的管理页面`"
            @click="goTarget(row)"
          >{{ row.targetName }}</a>
          <span v-else class="muted target-name">已删除</span>
        </div>
      </template>
    </el-table-column>
      <el-table-column label="评分" width="80">
        <template #default="{ row }">
          <span v-if="row.targetType === 1 && row.rating" class="score">★ {{ row.rating }}</span>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="时间" width="165" />
      <el-table-column label="状态" width="140">
        <template #default="{ row }">
          <el-tag :type="{ 1: 'success', 0: 'warning', 2: 'danger' }[row.status] || 'info'" effect="plain">
            {{ row.status === 1 ? '展示中' : row.status === 2 ? '已驳回' : '待审核/隐藏' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <div class="ops">
            <el-button v-if="row.status !== 1" text type="success" @click="pass(row)">通过</el-button>
            <el-button v-if="row.status === 0" text type="warning" @click="reject(row)">驳回</el-button>
            <el-button v-if="row.status === 1" text type="warning" @click="hide(row)">隐藏</el-button>
            <el-button text type="primary" @click="openPreview(row)">查看</el-button>
            <el-button text type="danger" @click="remove(row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
    </div>

    <div class="pager">
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" background layout="prev, pager, next, total" :total="total" @current-change="load" />
    </div>

    <el-dialog v-model="previewVisible" title="评论详情" width="540px">
      <template v-if="previewRow">
        <div class="preview-meta muted">
          {{ previewRow.user?.nickname || '匿名' }} · {{ previewRow.createTime }} ·
          {{ previewRow.targetType === 1 ? '店铺' : '笔记' }}：{{ previewRow.targetName || '已删除' }}
        </div>
        <p class="preview-text">{{ previewRow.content }}</p>
        <p v-if="previewRow.replyUser" class="muted">回复 @{{ previewRow.replyUser.nickname }}</p>
        <p v-if="previewRow.targetType === 1 && previewRow.rating" class="score">评分 ★ {{ previewRow.rating }}</p>
        <p v-if="previewRow.status === 2 && previewRow.auditRemark" class="reject-text">驳回原因：{{ previewRow.auditRemark }}</p>
      </template>
      <template #footer>
        <el-button @click="previewVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <RejectDialog
      v-model="rejectVisible"
      title="驳回留言"
      tip="请填写驳回原因，用户可在「我的留言」中看到"
      default-reason="留言含站外联系方式或广告信息，请修改后重新提交"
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

.user-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-cell img {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
}

.user-link {
  color: inherit;
  text-decoration: none;
  cursor: pointer;
}

.user-link:hover span {
  color: var(--brand);
}

.content {
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.content-cell {
  cursor: pointer;
}

.target-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.target-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.target-link {
  color: var(--ink);
  cursor: pointer;
}

.target-link:hover {
  color: var(--ink);
  text-decoration: underline;
}

.ops {
  display: flex;
  align-items: center;
  gap: 2px;
  min-height: 44px;
}

:deep(.el-table__body td.el-table__cell) {
  height: 64px;
}

.preview-meta {
  font-size: 14px;
}

.preview-text {
  margin: 12px 0 6px;
  font-size: 16px;
  line-height: 1.9;
  white-space: pre-wrap;
  color: var(--ink);
}

.reject-text {
  margin: 10px 0 0;
  padding: 8px 12px;
  border-radius: 8px;
  background: #fdeeea;
  color: #c0392b;
  font-size: 14px;
  line-height: 1.7;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}
</style>
