<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { showSuccess } from '@/utils/message'
import { adminApi } from '@/api'
import { useStableListHeight } from '@/composables/useStableListHeight'

const loading = ref(true)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const category = ref('')
const categories = ref(['辱骂', '色情', '广告导流', '违法', '其他'])
const tableRef = ref(null)
const { minHeight, measure } = useStableListHeight(tableRef, 530)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref()
const form = reactive({ word: '', category: '辱骂' })
const rules = {
  word: [{ required: true, message: '请输入违规词', trigger: 'blur' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }]
}

const tagTypes = { 辱骂: 'danger', 色情: 'warning', 广告导流: 'primary', 违法: 'danger', 其他: 'info' }

async function load() {
  loading.value = true
  try {
    const data = await adminApi.auditWords({
      page: page.value,
      size: size.value,
      keyword: keyword.value || undefined,
      category: category.value || undefined
    })
    rows.value = data.records
    total.value = data.total
    measure()
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

async function reset() {
  await ElMessageBox.confirm('确定重置当前搜索与筛选条件吗？', '重置', {
    type: 'warning',
    confirmButtonText: '重置',
    cancelButtonText: '取消'
  })
  keyword.value = ''
  category.value = ''
  page.value = 1
  load()
}

function openCreate() {
  Object.assign(form, { word: '', category: '辱骂' })
  dialogVisible.value = true
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    await adminApi.addAuditWord({ ...form })
    showSuccess('已添加，立即生效')
    dialogVisible.value = false
    page.value = 1
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确定删除违规词「${row.word}」吗？删除后该词不再触发自动审核。`, '删除违规词', {
    type: 'warning'
  })
  await adminApi.deleteAuditWord(row.id)
  showSuccess('已删除')
  if (rows.value.length === 1 && page.value > 1) page.value -= 1
  load()
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').slice(0, 16) : '-'
}

onMounted(load)
</script>

<template>
  <div class="panel">
    <div class="toolbar">
      <el-input
        v-model="keyword"
        class="kw"
        placeholder="搜索违规词"
        clearable
        @keyup.enter="search"
        @clear="search"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>
      <el-select v-model="category" class="cat" placeholder="全部分类" clearable @change="search">
        <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="reset">重置</el-button>
      <el-button type="primary" class="add-btn" @click="openCreate">新增违规词</el-button>
    </div>

    <p class="tip">命中违规词的评论会自动转入「待审核」，不会直接展示；删除词条后立即失效。</p>

    <div ref="tableRef" :style="minHeight ? { minHeight: minHeight + 'px' } : undefined">
    <el-table v-loading="loading && !rows.length" :data="rows" stripe :style="minHeight ? { minHeight: minHeight + 'px' } : null">
      <el-table-column label="违规词" min-width="200">
        <template #default="{ row }"><strong>{{ row.word }}</strong></template>
      </el-table-column>
      <el-table-column label="分类" width="140">
        <template #default="{ row }">
          <el-tag :type="tagTypes[row.category] || 'info'" effect="plain">{{ row.category }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="添加时间" width="200">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button text type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    </div>

    <div class="pager">
      <span class="muted">共 {{ total }} 个违规词</span>
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="sizes, prev, pager, next"
        @current-change="load"
        @size-change="search"
      />
    </div>

    <el-dialog v-model="dialogVisible" title="新增违规词" width="460px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="违规词" prop="word">
          <el-input v-model="form.word" maxlength="64" show-word-limit placeholder="如：辱骂、导流、违法用语" />
        </el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select v-model="form.category" style="width: 100%">
            <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">添加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.toolbar .kw {
  width: 240px;
}

.toolbar .cat {
  width: 150px;
}

.toolbar .add-btn {
  margin-left: auto;
}

.tip {
  margin: 14px 0 16px;
  font-size: 14px;
  color: var(--muted);
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18px;
}
</style>
