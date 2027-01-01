<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import MediaPlaceholder from '@/components/MediaPlaceholder.vue'
import { ElMessageBox } from 'element-plus'
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { adminApi, categoryApi, noteApi, shopApi } from '@/api'
import ImageUpload from '@/components/ImageUpload.vue'
import { useStableListHeight } from '@/composables/useStableListHeight'
import { useRoute } from 'vue-router'
import { guardEnter } from '@/utils/textarea'

const route = useRoute()
const loading = ref(true)
const rows = ref([])
const total = ref(0)
const categories = ref([])
const query = reactive({
  page: 1,
  size: 10,
  keyword: route.query.keyword || '',
  categoryId: route.query.categoryId || '',
  status: route.query.status !== undefined ? Number(route.query.status) : ''
})
const tableRef = ref(null)
const { minHeight, measure } = useStableListHeight(tableRef, 764)

const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref()
const form = reactive(emptyShop())
const rules = {
  name: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择菜系', trigger: 'change' }],
  region: [{ required: true, message: '请输入区域', trigger: 'blur' }],
  address: [{ required: true, message: '请输入详细地址', trigger: 'blur' }],
  avgPrice: [{ required: true, message: '请输入人均消费', trigger: 'blur' }]
}

const drawerVisible = ref(false)
const currentShop = ref(null)
const dishes = ref([])
const dishDialog = ref(false)
const dishForm = reactive(emptyDish())
const dishSaving = ref(false)

const noteStats = ref({})
const notesVisible = ref(false)
const notesShop = ref(null)
const shopNotes = ref([])
const shopNotesTotal = ref(0)
const shopNotesLoading = ref(false)
const shopNotesQuery = reactive({ page: 1, size: 8, status: '' })
const notePreviewVisible = ref(false)
const notePreviewLoading = ref(false)
const notePreview = ref(null)
const shopNotesTableRef = ref(null)
const { minHeight: shopNotesMinHeight, measure: measureShopNotes, reset: resetShopNotes } = useStableListHeight(shopNotesTableRef, 460)

const noteStatusText = { 0: '待审核', 1: '已发布', 2: '已驳回', 3: '已下架' }
const noteStatusType = { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }

function emptyShop() {
  return {
    id: null,
    name: '',
    categoryId: null,
    region: '',
    address: '',
    avgPrice: 50,
    businessHours: '10:00-21:00',
    phone: '',
    cover: '',
    images: [],
    description: '',
    tags: [],
    status: 1
  }
}

function emptyDish() {
  return { id: null, name: '', price: null, image: '', description: '', isRecommend: 0, sort: 0, status: 1 }
}

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.keyword) params.keyword = query.keyword
    if (query.categoryId) params.categoryId = query.categoryId
    if (query.status !== '') params.status = query.status
    const data = await adminApi.shops(params)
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

function openCreate() {
  Object.assign(form, emptyShop())
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, emptyShop(), {
    ...row,
    images: row.images || [],
    tags: row.tags || []
  })
  dialogVisible.value = true
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = { ...form }
    if (payload.id) {
      await adminApi.updateShop(payload.id, payload)
    } else {
      await adminApi.createShop(payload)
    }
    showSuccess('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function removeShop(row) {
  await ElMessageBox.confirm(`确定删除店铺「${row.name}」吗？`, '删除店铺', { type: 'warning' })
  await adminApi.deleteShop(row.id)
  showSuccess('已删除')
  load()
}

async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await adminApi.changeShopStatus(row.id, next)
    row.status = next
    showSuccess(next === 1 ? '店铺已上架' : '店铺已下架')
  } catch {
    row.status = row.status === 1 ? 0 : 1
  }
}

async function openDishes(row) {
  currentShop.value = row
  drawerVisible.value = true
  await loadDishes(row.id)
}

async function loadDishes(shopId) {
  const detail = await shopApi.detail(shopId)
  dishes.value = detail.dishes || []
}

function openDishCreate() {
  Object.assign(dishForm, emptyDish())
  dishDialog.value = true
}

function openDishEdit(dish) {
  Object.assign(dishForm, emptyDish(), dish)
  dishDialog.value = true
}

async function submitDish() {
  if (!dishForm.name) return showWarning('请输入菜品名称')
  if (dishForm.price === null || dishForm.price < 0) return showWarning('请输入正确的价格')
  dishSaving.value = true
  try {
    await adminApi.saveDish(currentShop.value.id, { ...dishForm })
    showSuccess('保存成功')
    dishDialog.value = false
    await loadDishes(currentShop.value.id)
  } finally {
    dishSaving.value = false
  }
}

async function removeDish(dish) {
  await ElMessageBox.confirm(`删除菜品「${dish.name}」？`, '提示', { type: 'warning' })
  await adminApi.deleteDish(dish.id)
  showSuccess('已删除')
  await loadDishes(currentShop.value.id)
}

async function toggleDish(dish) {
  const next = dish.status === 0 ? 1 : 0
  await adminApi.updateDishStatus(dish.id, next)
  dish.status = next
  showSuccess(next === 1 ? '菜品已上架' : '菜品已下架')
}

async function loadNoteStats() {
  const stats = await adminApi.shopNoteStats()
  noteStats.value = Object.fromEntries((stats || []).map((item) => [item.shopId, item]))
}

async function openNotes(row) {
  notesShop.value = row
  notesVisible.value = true
  shopNotesQuery.page = 1
  shopNotesQuery.status = ''
  resetShopNotes()
  await loadShopNotes()
}

async function loadShopNotes() {
  if (!notesShop.value) return
  shopNotesLoading.value = true
  try {
    const params = { page: shopNotesQuery.page, size: shopNotesQuery.size, shopId: notesShop.value.id }
    if (shopNotesQuery.status !== '') params.status = shopNotesQuery.status
    const data = await adminApi.notes(params)
    shopNotes.value = data.records
    shopNotesTotal.value = data.total
    measureShopNotes()
  } finally {
    shopNotesLoading.value = false
  }
}

function searchShopNotes() {
  shopNotesQuery.page = 1
  loadShopNotes()
}

async function openNotePreview(note) {
  notePreviewVisible.value = true
  notePreviewLoading.value = true
  notePreview.value = null
  try {
    notePreview.value = await noteApi.detail(note.id)
  } finally {
    notePreviewLoading.value = false
  }
}

async function removeShopNote(note) {
  await ElMessageBox.confirm(`删除后不可恢复，确定删除「${note.title}」？`, '删除笔记', { type: 'warning' })
  await noteApi.remove(note.id)
  showSuccess('已删除')
  await Promise.all([loadShopNotes(), loadNoteStats()])
}

async function toggleShopNote(note) {
  const online = note.status === 1
  if (online) {
    await adminApi.offlineNote(note.id)
    note.status = 3
    showSuccess('已下架，前台不再展示')
  } else {
    await adminApi.onlineNote(note.id)
    note.status = 1
    showSuccess('已上架')
  }
  loadNoteStats()
}

onMounted(async () => {
  categories.value = await categoryApi.list()
  load()
  loadNoteStats()
})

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
    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="搜索店铺名称 / 地址" clearable style="width: 240px" @keyup.enter="search" />
      <el-select v-model="query.categoryId" placeholder="全部菜系" clearable style="width: 140px" @change="search">
        <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="query.status" placeholder="上架状态" clearable style="width: 130px" @change="search">
        <el-option label="已上架" :value="1" />
        <el-option label="已下架" :value="0" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button type="success" @click="openCreate">新增店铺</el-button>
      <span class="muted" style="margin-left: auto">共 {{ total }} 家店铺</span>
    </div>

      <div ref="tableRef" :style="minHeight ? { minHeight: minHeight + 'px' } : undefined">
    <el-table v-loading="loading && !rows.length" :data="rows" stripe :style="minHeight ? { minHeight: minHeight + 'px' } : null">
      <el-table-column label="店铺" min-width="220">
        <template #default="{ row }">
          <div class="shop-cell">
            <img v-if="row.cover" :src="row.cover" alt="cover" />
            <MediaPlaceholder v-else compact text="暂无实图" />
            <div>
              <strong>{{ row.name }}</strong>
              <div class="muted">{{ row.categoryName }} · {{ row.region }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="address" label="地址" min-width="160" show-overflow-tooltip />
      <el-table-column label="人均" width="90">
        <template #default="{ row }">¥{{ row.avgPrice }}</template>
      </el-table-column>
      <el-table-column label="评分" width="110">
        <template #default="{ row }">
          <span class="score">★ {{ row.score }}</span>
          <span class="muted"> ({{ row.scoreCount }})</span>
        </template>
      </el-table-column>
      <el-table-column prop="viewCount" label="浏览" width="80" />
      <el-table-column label="笔记" width="110">
        <template #default="{ row }">
          <span v-if="noteStats[row.id]">
            {{ noteStats[row.id].published }}<span class="muted"> / {{ noteStats[row.id].total }} 篇</span>
          </span>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="200">
        <template #default="{ row }">
          <div class="status-cell">
            <el-switch :model-value="row.status === 1" @change="toggleStatus(row)" />
            <span class="status-text" :class="{ off: row.status !== 1 }">{{ row.status === 1 ? '已上架' : '已下架' }}</span>
            <span
              v-if="row.openNow === true || row.openNow === false"
              class="open-tag"
              :class="row.openNow ? 'open' : 'closed'"
            >{{ row.openNow ? '营业中' : '已打烊' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <div class="ops">
            <el-button text type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button text type="primary" @click="openDishes(row)">菜品</el-button>
            <el-button text type="primary" @click="openNotes(row)">笔记</el-button>
            <el-button text type="danger" @click="removeShop(row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
      </el-table>
      </div>

    <div class="pager">
      <el-pagination v-model:current-page="query.page" v-model:page-size="query.size" background layout="prev, pager, next, total" :total="total" @current-change="load" />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑店铺' : '新增店铺'" width="680px" top="6vh">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="店铺名称" prop="name">
          <el-input v-model="form.name" maxlength="80" />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="菜系" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="选择菜系" style="width: 100%">
              <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="区域" prop="region">
        <el-input v-model="form.region" placeholder="如 渝中区" />
          </el-form-item>
        </div>
        <el-form-item label="详细地址" prop="address">
          <el-input v-model="form.address" />
        </el-form-item>
        <div class="form-row">
          <el-form-item label="人均消费" prop="avgPrice">
            <el-input-number v-model="form.avgPrice" :min="0" :precision="0" style="width: 100%" />
          </el-form-item>
          <el-form-item label="营业时间">
            <el-input v-model="form.businessHours" placeholder="10:00-21:00" />
          </el-form-item>
        </div>
        <div class="form-row">
          <el-form-item label="联系电话">
            <el-input v-model="form.phone" />
          </el-form-item>
          <el-form-item label="状态">
            <el-radio-group v-model="form.status">
              <el-radio :value="1">上架</el-radio>
              <el-radio :value="0">已下架</el-radio>
            </el-radio-group>
          </el-form-item>
        </div>
        <el-form-item label="封面图">
          <ImageUpload v-model="form.cover" :limit="1" tip="封面" />
        </el-form-item>
        <el-form-item label="店铺图集">
          <ImageUpload v-model="form.images" :limit="6" tip="图集" />
        </el-form-item>
        <el-form-item label="特色标签">
          <el-select
            v-model="form.tags"
            multiple
            filterable
            allow-create
            default-first-option
            :multiple-limit="6"
            placeholder="输入后回车添加，最多 6 个"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="店铺简介">
            <el-input
              v-model="form.description"
              type="textarea"
              :autosize="{ minRows: 3 }"
              resize="none"
              maxlength="300"
              show-word-limit
              @keydown="guardEnter"
            />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawerVisible" :title="`${currentShop?.name || ''} · 菜品管理`" size="520px">
      <div class="drawer-head">
        <span class="muted">共 {{ dishes.length }} 道菜品</span>
        <el-button type="primary" size="small" @click="openDishCreate">新增菜品</el-button>
      </div>
      <div v-for="dish in dishes" :key="dish.id" class="dish-row">
          <img v-if="dish.image" :src="dish.image" alt="dish" />
          <MediaPlaceholder v-else compact text="暂无实图" />
        <div class="dish-info">
          <strong>
            {{ dish.name }}
            <el-tag v-if="dish.isRecommend === 1" size="small" type="danger">招牌</el-tag>
            <el-tag v-if="dish.status === 0" size="small" type="info">已下架</el-tag>
          </strong>
          <small class="muted">{{ dish.description || '暂无描述' }}</small>
        </div>
        <span class="price">¥{{ dish.price }}</span>
        <el-button text :type="dish.status === 0 ? 'success' : 'warning'" @click="toggleDish(dish)">
          {{ dish.status === 0 ? '上架' : '下架' }}
        </el-button>
        <el-button text type="primary" @click="openDishEdit(dish)">编辑</el-button>
        <el-button text type="danger" @click="removeDish(dish)">删除</el-button>
      </div>
      <el-empty v-if="!dishes.length" description="还没有菜品，先添加一道招牌菜吧" />
    </el-drawer>

    <el-dialog v-model="dishDialog" :title="dishForm.id ? '编辑菜品' : '新增菜品'" width="520px">
      <el-form :model="dishForm" label-width="80px">
        <el-form-item label="菜品名称" required>
          <el-input v-model="dishForm.name" maxlength="60" />
        </el-form-item>
        <el-form-item label="价格" required>
          <el-input-number v-model="dishForm.price" :min="0" :precision="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="菜品图片">
          <ImageUpload v-model="dishForm.image" :limit="1" tip="菜品" />
        </el-form-item>
        <el-form-item label="菜品描述">
            <el-input
              v-model="dishForm.description"
              type="textarea"
              :autosize="{ minRows: 3 }"
              resize="none"
              maxlength="200"
              @keydown="guardEnter"
            />
        </el-form-item>
        <el-form-item label="招牌菜">
          <el-switch v-model="dishForm.isRecommend" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="dishForm.sort" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="上架状态">
          <el-switch v-model="dishForm.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dishDialog = false">取消</el-button>
        <el-button type="primary" :loading="dishSaving" @click="submitDish">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="notesVisible" :title="`${notesShop?.name || ''} · 探店笔记`" width="960px" top="8vh">
      <div class="notes-head">
        <span class="muted">
          共 {{ shopNotesTotal }} 篇 · 已发布 {{ noteStats[notesShop?.id]?.published || 0 }} 篇
        </span>
        <el-select v-model="shopNotesQuery.status" placeholder="全部状态" clearable size="small" style="width: 120px" @change="searchShopNotes">
          <el-option label="待审核" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已驳回" :value="2" />
          <el-option label="已下架" :value="3" />
        </el-select>
      </div>
      <div ref="shopNotesTableRef" :style="shopNotesMinHeight ? { minHeight: shopNotesMinHeight + 'px' } : undefined">
      <el-table v-loading="shopNotesLoading" :data="shopNotes" stripe max-height="460">
        <el-table-column label="笔记" min-width="260">
          <template #default="{ row }">
            <div class="note-cell" @click="openNotePreview(row)">
              <img v-if="row.cover" :src="row.cover" alt="cover" />
              <MediaPlaceholder v-else compact text="暂无实图" />
              <div>
                <strong>{{ row.title }}</strong>
                <div class="muted">{{ row.author?.nickname || '未知作者' }} · {{ row.type === 2 ? '短视频' : '图文' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="noteStatusType[row.status] || 'info'" effect="plain">{{ noteStatusText[row.status] || '未知' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="165" />
        <el-table-column label="数据" width="140">
          <template #default="{ row }">
            <span class="muted">{{ row.viewCount }} 浏览 · {{ row.likeCount }} 赞</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="260">
          <template #default="{ row }">
            <el-button v-if="row.status === 1" text type="warning" @click="toggleShopNote(row)">下架</el-button>
            <el-button v-else-if="row.status === 0 || row.status === 3" text type="success" @click="toggleShopNote(row)">上架</el-button>
            <el-button text type="primary" @click="openNotePreview(row)">查看</el-button>
            <el-button text type="danger" @click="removeShopNote(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      </div>
      <div class="pager">
        <el-pagination
          v-model:current-page="shopNotesQuery.page"
          v-model:page-size="shopNotesQuery.size"
          background
          layout="prev, pager, next, total"
          :total="shopNotesTotal"
          @current-change="loadShopNotes"
        />
      </div>
    </el-dialog>

    <el-dialog v-model="notePreviewVisible" :title="notePreview?.title || '内容预览'" width="680px" top="8vh">
      <div v-loading="notePreviewLoading">
        <template v-if="notePreview">
          <div class="muted note-meta">
            {{ notePreview.author?.nickname || '未知作者' }} · {{ notePreview.createTime }} ·
            {{ notePreview.shopName || notesShop?.name || '未关联店铺' }}
          </div>
          <img v-if="notePreview.cover" :src="notePreview.cover" alt="cover" class="note-preview-cover" />
          <p class="note-preview-text">{{ notePreview.content }}</p>
        </template>
      </div>
      <template #footer>
        <el-button @click="notePreviewVisible = false">关闭</el-button>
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

.shop-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.shop-cell img {
  width: 52px;
  height: 52px;
  border-radius: 10px;
  object-fit: cover;
}

.shop-cell .muted {
  font-size: 14px;
}

.status-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.status-text {
  color: #1f8b4c;
  font-size: 13px;
  white-space: nowrap;
}

.status-text.off {
  color: #8a8a8a;
}

.open-tag {
  padding: 1px 7px;
  border-radius: 6px;
  font-size: 12px;
  line-height: 18px;
  white-space: nowrap;
}

.open-tag.open {
  background: #e8f7ee;
  color: #1f8b4c;
}

.open-tag.closed {
  background: #f1f1f1;
  color: #8a8a8a;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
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

.drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.dish-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px dashed var(--line);
}

.dish-row img {
  width: 58px;
  height: 58px;
  border-radius: 10px;
  object-fit: cover;
}

.dish-info {
  flex: 1;
  min-width: 0;
}

.dish-info small {
  display: block;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.price {
  color: var(--brand);
  font-weight: 700;
}

.notes-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.note-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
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

.note-meta {
  font-size: 14px;
}

.note-preview-cover {
  width: 100%;
  max-height: 300px;
  object-fit: cover;
  border-radius: 12px;
  margin: 12px 0;
}

.note-preview-text {
  margin: 12px 0 0;
  font-size: 16px;
  line-height: 1.9;
  white-space: pre-wrap;
  color: var(--ink);
  max-height: 300px;
  overflow: auto;
}
</style>
