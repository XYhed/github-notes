<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessageBox } from 'element-plus'
import { showSuccess, showError } from '@/utils/message'
import { adminApi } from '@/api'
import { useStableListHeight } from '@/composables/useStableListHeight'

const tab = ref('category')
const tabs = [
  { key: 'category', label: '菜系' },
  { key: 'region', label: '区域' },
  { key: 'price', label: '人均价格' },
  { key: 'hot', label: '热门推荐' }
]

const loading = ref(false)
const rows = ref([])
const page = ref(1)
const pageSize = 10
const categoryRef = ref(null)
const optionRef = ref(null)
const { minHeight: categoryMin, measure: measureCategory } = useStableListHeight(categoryRef, 530)
const { minHeight: optionMin, measure: measureOption } = useStableListHeight(optionRef, 530)
const pagedRows = computed(() => rows.value.slice((page.value - 1) * pageSize, page.value * pageSize))
const pagedOptions = computed(() => options.value.slice((page.value - 1) * pageSize, page.value * pageSize))
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref()
const form = reactive({ id: null, name: '', icon: '🍜', sort: 0, status: 1 })
const rules = { name: [{ required: true, message: '请输入菜系名称', trigger: 'blur' }] }

const icons = ['🍜', '🥟', '🍢', '🌶️', '🍲', '🍚', '🍰', '☕', '🍵', '🥘', '🍤', '🥩']

// ---------------- 筛选项（区域 / 人均价格 / 热门推荐） ----------------
const options = ref([])
const shops = ref([])
const optionDialog = ref(false)
const optionSaving = ref(false)
const optionForm = reactive({ id: null, type: 'region', label: '', value: '', sort: 0, status: 1 })
const priceForm = reactive({ min: '', max: '' })
const hotShopId = ref('')

const activeLabel = computed(() => tabs.find((item) => item.key === tab.value)?.label || '菜系')
const isOptionTab = computed(() => tab.value !== 'category')
const optionTip = computed(() => {
  if (tab.value === 'region') return '区域用于前台“按区域筛选”，建议与店铺所在区域保持一致。'
  if (tab.value === 'price') return '人均价格区间用于前台筛选，值使用“最低-最高”，留空表示不限。'
  return '热门推荐决定首页“热门探店”展示的店铺及顺序，取消启用后按浏览量自动推荐。'
})

async function loadCategories() {
  loading.value = true
  try {
    rows.value = await adminApi.categories()
  } finally {
    loading.value = false
  }
  if (page.value > 1 && (page.value - 1) * pageSize >= rows.value.length) page.value = 1
  measureCategory()
}

async function loadOptions() {
  if (!isOptionTab.value) return
  loading.value = true
  try {
    options.value = await adminApi.filters(tab.value)
  } finally {
    loading.value = false
  }
  if (page.value > 1 && (page.value - 1) * pageSize >= options.value.length) page.value = 1
  measureOption()
}

async function loadShops() {
  if (tab.value !== 'hot' || shops.value.length) return
  const data = await adminApi.shops({ page: 1, size: 100 })
  shops.value = data.records
}

function switchTab() {
  page.value = 1
  loadOptions()
  loadShops()
}

function openCreate() {
  if (isOptionTab.value) {
    Object.assign(optionForm, { id: null, type: tab.value, label: '', value: '', sort: options.value.length, status: 1 })
    Object.assign(priceForm, { min: '', max: '' })
    hotShopId.value = ''
    optionDialog.value = true
    return
  }
  Object.assign(form, { id: null, name: '', icon: '🍜', sort: 0, status: 1 })
  dialogVisible.value = true
}

function openEdit(row) {
  if (isOptionTab.value) {
    Object.assign(optionForm, { id: row.id, type: row.type, label: row.label, value: row.value, sort: row.sort, status: row.status })
    if (row.type === 'price') {
      const [min, max] = String(row.value).split('-')
      Object.assign(priceForm, { min: min || '', max: max || '' })
    }
    if (row.type === 'hot') {
      hotShopId.value = String(row.value)
    }
    optionDialog.value = true
    return
  }
  Object.assign(form, row)
  dialogVisible.value = true
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (form.id) {
      await adminApi.updateCategory(form.id, { ...form })
    } else {
      await adminApi.createCategory({ ...form })
    }
    showSuccess('保存成功')
    dialogVisible.value = false
    loadCategories()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确定删除菜系「${row.name}」吗？该菜系下不能有店铺。`, '删除菜系', { type: 'warning' })
  await adminApi.deleteCategory(row.id)
  showSuccess('已删除')
  loadCategories()
}

function buildOptionPayload() {
  const payload = {
    type: optionForm.type,
    label: optionForm.label.trim(),
    value: optionForm.value.trim(),
    sort: optionForm.sort,
    status: optionForm.status
  }
  if (optionForm.type === 'region') {
    if (!payload.label) {
      showError('请填写区域名称')
      return null
    }
    payload.value = payload.label
  }
  if (optionForm.type === 'price') {
    if (!priceForm.min && !priceForm.max) {
      showError('请至少填写价格区间的下限或上限')
      return null
    }
    payload.value = `${priceForm.min || ''}-${priceForm.max || ''}`
    if (!payload.label) {
      payload.label = `${priceForm.min || '0'}-${priceForm.max || '不限'} 元`
    }
  }
  if (optionForm.type === 'hot') {
    if (!hotShopId.value) {
      showError('请选择要推荐的店铺')
      return null
    }
    payload.value = String(hotShopId.value)
    payload.label = shops.value.find((shop) => String(shop.id) === String(hotShopId.value))?.name || payload.label
  }
  return payload
}

async function submitOption() {
  const payload = buildOptionPayload()
  if (!payload) return
  optionSaving.value = true
  try {
    if (optionForm.id) {
      await adminApi.updateFilter(optionForm.id, payload)
    } else {
      await adminApi.createFilter(payload)
    }
    showSuccess('保存成功')
    optionDialog.value = false
    loadOptions()
  } finally {
    optionSaving.value = false
  }
}

async function removeOption(row) {
  await ElMessageBox.confirm(`确定删除「${row.label}」吗？`, '删除筛选项', { type: 'warning' })
  await adminApi.deleteFilter(row.id)
  showSuccess('已删除')
  loadOptions()
}

onMounted(loadCategories)
</script>

<template>
  <div class="panel">
    <el-tabs v-model="tab" class="filter-tabs" @tab-change="switchTab">
      <el-tab-pane v-for="item in tabs" :key="item.key" :label="item.label" :name="item.key" />
    </el-tabs>

    <div class="toolbar">
      <p class="muted">
        {{ tab === 'category'
          ? '菜系用于前台分类导航与筛选，删除前需先迁移该菜系下的店铺。'
          : optionTip }}
      </p>
      <el-button type="primary" style="margin-left: auto" @click="openCreate">新增{{ activeLabel }}</el-button>
    </div>

    <template v-if="!isOptionTab">
    <div ref="categoryRef" :style="categoryMin ? { minHeight: categoryMin + 'px' } : undefined">
    <el-table v-loading="loading" :data="pagedRows" stripe>
      <el-table-column label="图标" width="80">
        <template #default="{ row }"><span class="icon">{{ row.icon }}</span></template>
      </el-table-column>
      <el-table-column prop="name" label="菜系名称" min-width="150" />
      <el-table-column prop="sort" label="排序" width="100" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
            {{ row.status === 1 ? '展示中' : '已隐藏' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button text type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    </div>
    <el-pagination
      v-if="rows.length > pageSize"
      v-model:current-page="page"
      class="list-pager"
      :page-size="pageSize"
      :total="rows.length"
      layout="total, prev, pager, next"
      background
    />
    </template>

    <template v-else>
    <div ref="optionRef" :style="optionMin ? { minHeight: optionMin + 'px' } : undefined">
    <el-table v-loading="loading" :data="pagedOptions" stripe>
      <el-table-column :label="tab === 'hot' ? '店铺名称' : '展示名称'" min-width="180">
        <template #default="{ row }">
          <strong>{{ row.label }}</strong>
        </template>
      </el-table-column>
      <el-table-column :label="tab === 'price' ? '价格区间' : tab === 'hot' ? '店铺 ID' : '区域值'" width="160">
        <template #default="{ row }">
          <span class="muted">{{ tab === 'price' ? `${row.value} 元` : row.value }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="100" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
            {{ row.status === 1 ? '启用中' : '已停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button text type="danger" @click="removeOption(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    </div>
    <el-pagination
      v-if="options.length > pageSize"
      v-model:current-page="page"
      class="list-pager"
      :page-size="pageSize"
      :total="options.length"
      layout="total, prev, pager, next"
      background
    />
    </template>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑菜系' : '新增菜系'" width="460px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="菜系名称" prop="name">
          <el-input v-model="form.name" maxlength="20" />
        </el-form-item>
        <el-form-item label="图标">
          <div class="icon-picker">
            <button
              v-for="icon in icons"
              :key="icon"
              type="button"
              :class="{ active: form.icon === icon }"
              @click="form.icon = icon"
            >
              {{ icon }}
            </button>
          </div>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">展示中</el-radio>
            <el-radio :value="0">隐藏</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="optionDialog" :title="`${optionForm.id ? '编辑' : '新增'}${activeLabel}`" width="480px">
      <el-form label-width="92px">
        <el-form-item v-if="tab === 'region'" label="区域名称">
          <el-input v-model="optionForm.label" maxlength="30" placeholder="如 渝中区" />
        </el-form-item>

        <template v-if="tab === 'price'">
          <el-form-item label="下限（元）">
            <el-input-number v-model="priceForm.min" :min="0" :max="9999" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="上限（元）">
            <el-input-number v-model="priceForm.max" :min="0" :max="9999" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="展示名称">
            <el-input v-model="optionForm.label" maxlength="30" placeholder="留空自动生成，如 30-60 元" />
          </el-form-item>
        </template>

        <el-form-item v-if="tab === 'hot'" label="推荐店铺">
          <el-select v-model="hotShopId" filterable placeholder="选择店铺" style="width: 100%">
            <el-option v-for="shop in shops" :key="shop.id" :label="shop.name" :value="String(shop.id)" />
          </el-select>
        </el-form-item>

        <el-form-item label="排序">
          <el-input-number v-model="optionForm.sort" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="optionForm.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="optionDialog = false">取消</el-button>
        <el-button type="primary" :loading="optionSaving" @click="submitOption">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.filter-tabs {
  margin-bottom: 6px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 18px;
}

.toolbar p {
  margin: 0;
  font-size: 15px;
}

.icon {
  font-size: 22px;
}

.icon-picker {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.icon-picker button {
  width: 38px;
  height: 38px;
  border-radius: 9px;
  border: 1px solid var(--line);
  background: #fff;
  cursor: pointer;
  font-size: 18px;
}

.icon-picker button.active {
  border-color: var(--brand);
  background: #fff1e9;
}

.list-pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
