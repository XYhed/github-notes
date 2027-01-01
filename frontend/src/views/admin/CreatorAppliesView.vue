<script setup>
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { onMounted, reactive, ref } from 'vue'

import { adminApi } from '@/api'
import { guardEnter } from '@/utils/textarea'
import { useStableListHeight } from '@/composables/useStableListHeight'

const loading = ref(false)
const rows = ref([])
const tableRef = ref(null)
const { minHeight, measure } = useStableListHeight(tableRef, 530)
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '', status: 0 })

const dialogVisible = ref(false)
const current = ref(null)
const form = reactive({ status: 1, auditRemark: '' })
const saving = ref(false)

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size, status: query.status }
    if (query.keyword) params.keyword = query.keyword
    const data = await adminApi.creatorApplies(params)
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

function openAudit(row, status) {
  current.value = row
  form.status = status
  form.auditRemark = status === 1 ? '资料完整，欢迎加入创作者社区' : '作品数量不足，请补充后再提交'
  dialogVisible.value = true
}

async function submit() {
  if (form.status === 2 && !form.auditRemark.trim()) {
    return showWarning('请填写驳回原因')
  }
  saving.value = true
  try {
    await adminApi.auditCreator(current.value.id, { ...form })
    current.value.status = form.status
    current.value.auditRemark = form.auditRemark
    showSuccess('审核完成')
    dialogVisible.value = false
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="panel">
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索账号 / 昵称 / 真实姓名" clearable style="width: 260px" @keyup.enter="search" />
      <el-radio-group v-model="query.status" @change="search">
        <el-radio-button :value="0">待审核</el-radio-button>
        <el-radio-button :value="1">已通过</el-radio-button>
        <el-radio-button :value="2">已驳回</el-radio-button>
      </el-radio-group>
      <span class="muted" style="margin-left: auto">共 {{ total }} 条申请</span>
    </div>

    <div ref="tableRef" :style="minHeight ? { minHeight: minHeight + 'px' } : undefined">
    <el-table v-loading="loading && !rows.length" :data="rows" stripe :style="minHeight ? { minHeight: minHeight + 'px' } : null">
      <el-table-column label="申请人" width="180">
        <template #default="{ row }">
          <router-link :to="{ path: `/admin/users/${row.userId}/content`, query: { from: 'applies' } }" class="user-cell" :title="`查看 ${row.nickname} 的笔记与评论`">
            <img :src="row.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
            <div>
              <strong>{{ row.nickname }}</strong>
              <div class="muted">@{{ row.username }}</div>
            </div>
          </router-link>
        </template>
      </el-table-column>
      <el-table-column prop="realName" label="真实姓名" width="110" />
      <el-table-column prop="phone" label="联系电话" width="140" />
      <el-table-column prop="intro" label="创作方向" min-width="200" show-overflow-tooltip />
      <el-table-column prop="works" label="代表作品" min-width="220" show-overflow-tooltip />
      <el-table-column prop="createTime" label="申请时间" width="170" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 0 ? 'warning' : row.status === 1 ? 'success' : 'danger'" effect="plain">
            {{ row.status === 0 ? '待审核' : row.status === 1 ? '已通过' : '已驳回' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 0">
            <el-button text type="success" @click="openAudit(row, 1)">通过</el-button>
            <el-button text type="danger" @click="openAudit(row, 2)">驳回</el-button>
          </template>
          <span v-else class="muted">{{ row.auditRemark || '—' }}</span>
        </template>
      </el-table-column>
    </el-table>
    </div>

    <div class="pager">
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" background layout="prev, pager, next, total" :total="total" @current-change="load" />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.status === 1 ? '通过创作者认证' : '驳回创作者申请'" width="460px">
      <el-descriptions v-if="current" :column="1" border size="small" style="margin-bottom: 16px">
        <el-descriptions-item label="申请人">{{ current.nickname }}（@{{ current.username }}）</el-descriptions-item>
        <el-descriptions-item label="创作方向">{{ current.intro || '—' }}</el-descriptions-item>
        <el-descriptions-item label="代表作品">{{ current.works || '—' }}</el-descriptions-item>
      </el-descriptions>
      <el-form label-position="top">
        <el-form-item :label="form.status === 1 ? '审核意见' : '驳回原因'">
            <el-input
              v-model="form.auditRemark"
              type="textarea"
              :autosize="{ minRows: 3 }"
              resize="none"
              maxlength="200"
              show-word-limit
              @keydown="guardEnter"
            />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button :type="form.status === 1 ? 'success' : 'danger'" :loading="saving" @click="submit">
          确认{{ form.status === 1 ? '通过' : '驳回' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 9px;
}

.user-cell img {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  object-fit: cover;
}

.user-cell .muted {
  font-size: 14px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 18px;
}
</style>
