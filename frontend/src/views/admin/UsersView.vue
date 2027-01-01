<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessageBox } from 'element-plus'
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { adminApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import RoleTag from '@/components/RoleTag.vue'
import { useStableListHeight } from '@/composables/useStableListHeight'
import { useRoute, useRouter } from 'vue-router'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const loading = ref(true)
const rows = ref([])
const total = ref(0)
const query = reactive({
  page: Number(route.query.page) || 1,
  size: 10,
  keyword: route.query.keyword || '',
  role: route.query.role || '',
  status: route.query.status !== undefined ? Number(route.query.status) : ''
})
const tableRef = ref(null)
const { minHeight, measure } = useStableListHeight(tableRef, 590)

const roleVisible = ref(false)
const roleRow = ref(null)
const roleForm = reactive({ role: 'USER', reason: '' })
const DEFAULT_DEMOTE_REASON = '由于你账号违规，现已经降级。'
const savingRole = ref(false)
const needReason = computed(() => roleRow.value?.role === 'CREATOR' && roleForm.role === 'USER')

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.keyword) params.keyword = query.keyword
    if (query.role) params.role = query.role
    if (query.status !== '') params.status = query.status
    const data = await adminApi.users(params)
    rows.value = data.records
    total.value = data.total
    measure()
    // 把页码写进地址栏，进入用户主页后返回时仍停留在原页
    if (String(route.query.page || '') !== String(query.page)) {
      router.replace({ query: { ...route.query, page: query.page } }).catch(() => {})
    }
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await adminApi.changeUserStatus(row.id, next)
    row.status = next
    showSuccess(next === 1 ? '账号已启用' : '账号已禁用')
  } catch {
    row.status = row.status === 1 ? 0 : 1
  }
}

async function resetPassword(row) {
  const { value } = await ElMessageBox.prompt(`为「${row.nickname}」设置新密码`, '重置密码', {
    inputPlaceholder: '至少 6 位',
    inputValidator: (val) => (val && val.length >= 6 ? true : '密码不少于 6 位')
  })
  await adminApi.resetPassword(row.id, value)
  showSuccess('密码已重置')
}

function openRole(row) {
  roleRow.value = row
  roleForm.role = row.role
  roleForm.reason = ''
  roleVisible.value = true
}

function onRoleChange(val) {
  if (val === 'USER' && !roleForm.reason.trim()) {
    roleForm.reason = DEFAULT_DEMOTE_REASON
  }
}

async function submitRole() {
  if (needReason.value && !roleForm.reason.trim()) {
    return showWarning('降级为美食爱好者时请填写降级原因')
  }
  savingRole.value = true
  try {
    await adminApi.changeUserRole(roleRow.value.id, roleForm.role, roleForm.reason.trim())
    roleRow.value.role = roleForm.role
    roleVisible.value = false
    showSuccess('权限已更新')
  } finally {
    savingRole.value = false
  }
}

watch(() => [query.page, query.size, query.role, query.status], load)
onMounted(load)
</script>

<template>
  <div class="panel">
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索账号 / 昵称 / 手机号" clearable style="width: 260px" @keyup.enter="search" />
      <el-select v-model="query.role" placeholder="全部角色" clearable style="width: 140px" @change="search">
        <el-option label="美食爱好者" value="USER" />
        <el-option label="探店创作者" value="CREATOR" />
        <el-option label="平台管理员" value="ADMIN" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 130px" @change="search">
        <el-option label="正常" :value="1" />
        <el-option label="已禁用" :value="0" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <span class="muted" style="margin-left: auto">共 {{ total }} 位用户</span>
    </div>

    <div ref="tableRef" :style="minHeight ? { minHeight: minHeight + 'px' } : undefined">
    <el-table v-loading="loading && !rows.length" :data="rows" stripe :style="minHeight ? { minHeight: minHeight + 'px' } : null">
      <el-table-column label="用户" min-width="200">
        <template #default="{ row }">
          <router-link :to="{ path: `/admin/users/${row.id}/content`, query: { from: 'users' } }" class="user-cell" :title="`管理 ${row.nickname} 的笔记与评论`">
            <img :src="row.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
            <div>
              <strong>{{ row.nickname }}</strong>
            </div>
          </router-link>
        </template>
      </el-table-column>
      <el-table-column label="账号" width="140">
        <template #default="{ row }">{{ row.username || '—' }}</template>
      </el-table-column>
      <el-table-column label="角色" width="120">
        <template #default="{ row }">
          <RoleTag :role="row.role" size="sm" />
        </template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" width="130">
        <template #default="{ row }">{{ row.phone || '—' }}</template>
      </el-table-column>
        <el-table-column label="内容数据" width="150">
        <template #default="{ row }">
          <span class="muted">{{ row.noteCount }} 笔记 · {{ row.commentCount }} 评论</span>
        </template>
      </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="180" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-switch
            :model-value="row.status === 1"
            :disabled="row.role === 'ADMIN'"
            @change="toggleStatus(row)"
          />
        </template>
      </el-table-column>
        <el-table-column label="操作" width="245" fixed="right">
        <template #default="{ row }">
          <div class="ops">
            <el-button text type="primary" @click="resetPassword(row)">重置密码</el-button>
            <el-button text type="primary" :disabled="row.role === 'ADMIN'" @click="openRole(row)">修改权限</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
    </div>

    <div class="pager">
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" background layout="prev, pager, next, total" :total="total" />
    </div>

    <el-dialog v-model="roleVisible" title="修改权限" width="420px">
      <div class="role-target" v-if="roleRow">
        <img :src="roleRow.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
        <div>
          <strong>{{ roleRow.nickname }}</strong>
          <div class="muted">{{ roleRow.username }}</div>
        </div>
      </div>
      <el-radio-group v-model="roleForm.role" class="role-group" @change="onRoleChange">
        <el-radio label="USER">美食爱好者</el-radio>
        <el-radio label="CREATOR">探店创作者</el-radio>
        <el-radio label="ADMIN">平台管理员</el-radio>
      </el-radio-group>
      <div v-if="needReason" class="reason-field">
        <div class="reason-label">降级原因 <span>*</span></div>
        <el-input
          v-model="roleForm.reason"
          type="textarea"
          :rows="3"
          maxlength="200"
          show-word-limit
          placeholder="请说明收回创作者权限的原因，用户登录时会看到该说明"
        />
      </div>
      <template #footer>
        <el-button @click="roleVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingRole" @click="submitRole">保存</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<style scoped>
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
  gap: 10px;
}

.user-cell img {
  width: 38px;
  height: 38px;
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

.role-target {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
}

.role-target img {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  object-fit: cover;
}

.role-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
  align-items: stretch;
  margin-top: 4px;
}

.role-group :deep(.el-radio) {
  display: flex;
  align-items: center;
  width: 100%;
  height: 46px;
  margin: 0;
  padding: 0 14px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fff;
  transition: border-color 0.2s, background 0.2s;
}

.role-group :deep(.el-radio.is-checked) {
  border-color: var(--brand);
  background: #fff6f1;
}

.role-group :deep(.el-radio__label) {
  font-size: 16px;
  padding-left: 10px;
}

.reason-field {
  margin-top: 18px;
}

.reason-label {
  margin-bottom: 8px;
  font-size: 15px;
  color: var(--ink-2);
}

.reason-label span {
  color: var(--brand);
}

</style>
