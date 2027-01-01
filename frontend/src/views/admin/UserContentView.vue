<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import MediaPlaceholder from '@/components/MediaPlaceholder.vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { showSuccess } from '@/utils/message'
import { adminApi, noteApi, userApi } from '@/api'
import RoleTag from '@/components/RoleTag.vue'
import { useStableListHeight } from '@/composables/useStableListHeight'

const route = useRoute()
const router = useRouter()
const userId = Number(route.params.id)
const user = ref(null)
const tab = ref('notes')

const backMap = {
  comments: { label: '返回评论管理', path: '/admin/comments' },
  applies: { label: '返回创作者审核', path: '/admin/creator-applies' },
  users: { label: '返回用户管理', path: '/admin/users' }
}
const backInfo = backMap[route.query.from] || backMap.users
const backPath = computed(() => {
  if (route.query.from === 'comments' && route.query.status) {
    return `/admin/comments?status=${route.query.status}`
  }
  return backInfo.path
})

function goBack() {
  router.push(backPath.value)
}

const notes = reactive({ records: [], total: 0, page: 1, size: 8, loading: true })
const comments = reactive({ records: [], total: 0, page: 1, size: 8, loading: true })

const noteDialog = ref(false)
const noteDetail = ref(null)
const noteLoading = ref(false)
const commentDialog = ref(false)
const commentRow = ref(null)

const notesTableRef = ref(null)
const commentsTableRef = ref(null)
const { minHeight: notesMinHeight, measure: measureNotes } = useStableListHeight(notesTableRef, 690)
const { minHeight: commentsMinHeight, measure: measureComments } = useStableListHeight(commentsTableRef, 680)

const statusText = { 0: '待审核', 1: '已发布', 2: '已驳回', 3: '已下架' }
const statusType = { 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' }

async function loadUser() {
  user.value = await userApi.detail(userId)
}

const bioDialog = ref(false)
const bioText = ref('')
const savingBio = ref(false)

function openBio() {
  bioText.value = user.value?.bio || ''
  bioDialog.value = true
}

async function saveBio() {
  savingBio.value = true
  try {
    await adminApi.updateUserBio(userId, bioText.value.trim())
    user.value.bio = bioText.value.trim()
    bioDialog.value = false
    showSuccess('个人简介已更新')
  } finally {
    savingBio.value = false
  }
}

async function loadNotes() {
  notes.loading = true
  try {
    const data = await adminApi.notes({ page: notes.page, size: notes.size, userId })
    notes.records = data.records
    notes.total = data.total
  } finally {
    notes.loading = false
  }
  measureNotes()
}

async function loadComments() {
  comments.loading = true
  try {
    const data = await adminApi.comments({ page: comments.page, size: comments.size, userId })
    comments.records = data.records
    comments.total = data.total
  } finally {
    comments.loading = false
  }
  measureComments()
}

function switchTab(name) {
  tab.value = name
  if (name === 'notes' && !notes.records.length) loadNotes()
  if (name === 'comments' && !comments.records.length) loadComments()
}

async function openNote(row) {
  noteDialog.value = true
  noteLoading.value = true
  noteDetail.value = null
  try {
    noteDetail.value = { ...(await noteApi.detail(row.id)), status: row.status, auditRemark: row.auditRemark }
  } finally {
    noteLoading.value = false
  }
}

function openComment(row) {
  commentRow.value = row
  commentDialog.value = true
}

function goTarget(row) {
  if (!row.targetName) return
  if (row.targetType === 1) {
    router.push({ path: '/admin/shops', query: { keyword: row.targetName } })
  } else {
    router.push({ path: '/admin/notes', query: { keyword: row.targetName } })
  }
  commentDialog.value = false
}

async function audit(row, status) {
  const text = status === 1 ? `通过「${row.title}」的审核？` : `驳回「${row.title}」？`
  await ElMessageBox.confirm(text, '内容审核', { type: status === 1 ? 'success' : 'warning' })
  await adminApi.auditNote(row.id, {
    status,
    auditRemark: status === 1 ? '内容真实，审核通过' : '内容不符合社区规范，请修改后重新提交'
  })
  row.status = status
  row.auditRemark = status === 1 ? '内容真实，审核通过' : '内容不符合社区规范，请修改后重新提交'
  showSuccess(status === 1 ? '已通过' : '已驳回')
}

async function offline(row) {
  await adminApi.offlineNote(row.id)
  row.status = 3
  showSuccess('已下架')
}

async function relist(row) {
  const remark = '平台重新上架'
  await adminApi.auditNote(row.id, { status: 1, auditRemark: remark })
  row.status = 1
  row.auditRemark = remark
  showSuccess('已上架')
}

async function removeNote(row) {
  await ElMessageBox.confirm(`删除后不可恢复，确定删除「${row.title}」？`, '删除内容', { type: 'warning' })
  await noteApi.remove(row.id)
  showSuccess('已删除')
  loadNotes()
}

async function toggleComment(row) {
  const next = row.status === 1 ? 0 : 1
  await adminApi.changeCommentStatus(row.id, next)
  row.status = next
  showSuccess(next === 1 ? '评论已恢复展示' : '评论已隐藏')
}

onMounted(async () => {
  await loadUser()
  loadNotes()
})
</script>

<template>
  <div class="panel">
    <div class="head">
      <div v-if="user" class="user">
        <img :src="user.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
        <div>
          <div class="name">
            {{ user.nickname }}
            <RoleTag :role="user.role" size="sm" />
          </div>
          <div class="muted">账号：{{ user.username }} · {{ user.noteCount || 0 }} 篇笔记 · {{ user.commentCount || 0 }} 条评论</div>
          <div class="bio-line">
            <span class="bio-text">{{ user.bio || '这位用户还没有填写个人简介' }}</span>
            <el-button text type="primary" size="small" @click="openBio">编辑简介</el-button>
          </div>
        </div>
      </div>
      <button type="button" class="back" @click="goBack">← {{ backInfo.label }}</button>
    </div>

    <div class="tabs-wrap">
    <div ref="notesTableRef" :style="tab === 'notes' && notesMinHeight ? { minHeight: notesMinHeight + 'px' } : undefined">
    <el-table v-if="tab === 'notes'" v-loading="notes.loading && !notes.records.length" :data="notes.records" stripe :style="notesMinHeight ? { minHeight: notesMinHeight + 'px' } : null">
        <el-table-column label="笔记" min-width="320">
          <template #header>
            <div class="head-tabs">
              <button class="active" @click="switchTab('notes')">笔记</button>
              <button @click="switchTab('comments')">评论</button>
            </div>
          </template>
          <template #default="{ row }">
            <div class="note-cell" @click="openNote(row)">
            <img v-if="row.cover" :src="row.cover" alt="cover" />
            <MediaPlaceholder v-else compact text="暂无实图" />
              <div>
                <strong>{{ row.title }}</strong>
                <div class="muted">{{ row.type === 2 ? '短视频' : '图文' }} · {{ row.shopName || '未关联店铺' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="数据" width="150">
          <template #default="{ row }">
            <span class="muted">{{ row.viewCount }} 浏览 · {{ row.likeCount }} 赞</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="170" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType[row.status]" effect="plain">{{ statusText[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="340" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button text type="primary" @click="openNote(row)">查看</el-button>
              <template v-if="row.status === 0">
                <el-button text type="success" @click="audit(row, 1)">通过</el-button>
                <el-button text type="danger" @click="audit(row, 2)">驳回</el-button>
              </template>
              <el-button v-if="row.status === 1" text type="warning" @click="offline(row)">下架</el-button>
              <el-button v-if="row.status === 3" text type="success" @click="relist(row)">上架</el-button>
              <el-button text type="primary" @click="router.push(`/admin/notes/${row.id}/edit`)">编辑</el-button>
              <el-button text type="danger" @click="removeNote(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>
      <div v-if="tab === 'notes'" class="pager">
        <el-pagination
          v-model:current-page="notes.page"
          :page-size="notes.size"
          background
          layout="prev, pager, next"
          :total="notes.total"
          @current-change="loadNotes"
        />
      </div>

    <div ref="commentsTableRef" :style="tab === 'comments' && commentsMinHeight ? { minHeight: commentsMinHeight + 'px' } : undefined">
    <el-table v-if="tab === 'comments'" v-loading="comments.loading && !comments.records.length" :data="comments.records" stripe :style="commentsMinHeight ? { minHeight: commentsMinHeight + 'px' } : null">
        <el-table-column label="评论内容" min-width="320">
          <template #header>
            <div class="head-tabs">
              <button @click="switchTab('notes')">笔记</button>
              <button class="active" @click="switchTab('comments')">评论</button>
            </div>
          </template>
          <template #default="{ row }">
            <div class="comment-cell" @click="openComment(row)">
              <div class="content">{{ row.content }}</div>
              <div v-if="row.replyUser" class="muted">回复 @{{ row.replyUser.nickname }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="对象" width="200">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="row.targetType === 1 ? 'warning' : 'success'">
              {{ row.targetType === 1 ? '店铺' : '笔记' }}
            </el-tag>
            <a v-if="row.targetName" class="target-link" @click="goTarget(row)">{{ row.targetName }}</a>
            <span v-else class="muted">已删除</span>
          </template>
        </el-table-column>
        <el-table-column label="评分" width="90" align="center">
          <template #default="{ row }">
            <span v-if="row.targetType === 1 && row.rating" class="score">★ {{ row.rating }}</span>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="时间" width="170" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch :model-value="row.status === 1" @change="toggleComment(row)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button text type="primary" @click="openComment(row)">查看</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      </div>
      <div v-if="tab === 'comments'" class="pager">
        <el-pagination
          v-model:current-page="comments.page"
          :page-size="comments.size"
          background
          layout="prev, pager, next"
          :total="comments.total"
          @current-change="loadComments"
        />
      </div>
    </div>

    <el-dialog v-model="noteDialog" :title="noteDetail?.title || '笔记详情'" width="680px" top="8vh">
      <div v-loading="noteLoading" class="preview">
        <template v-if="noteDetail">
          <div class="preview-meta muted">
            {{ noteDetail.author?.nickname || user?.nickname }} · {{ noteDetail.createTime }} · {{ noteDetail.shopName || '未关联店铺' }}
          </div>
          <img v-if="noteDetail.cover" :src="noteDetail.cover" alt="cover" class="preview-cover" />
          <p class="preview-text">{{ noteDetail.content }}</p>
          <div v-if="noteDetail.status === 2 || noteDetail.status === 3" class="preview-reason">
            <strong>{{ noteDetail.status === 3 ? '下架原因' : '驳回原因' }}：</strong>
            {{ noteDetail.auditRemark || '未填写' }}
          </div>
        </template>
      </div>
    </el-dialog>

    <el-dialog v-model="commentDialog" title="评论详情" width="520px">
      <template v-if="commentRow">
        <div class="preview-meta muted">
          {{ commentRow.user?.nickname || '匿名' }} · {{ commentRow.createTime }} ·
          {{ commentRow.targetType === 1 ? '店铺' : '笔记' }}：
          <a v-if="commentRow.targetName" class="target-link" @click="goTarget(commentRow)">{{ commentRow.targetName }}</a>
          <span v-else>已删除</span>
        </div>
        <p class="preview-text">{{ commentRow.content }}</p>
        <p v-if="commentRow.replyUser" class="muted">回复 @{{ commentRow.replyUser.nickname }}</p>
        <p v-if="commentRow.targetType === 1 && commentRow.rating" class="score">评分 ★ {{ commentRow.rating }}</p>
        <div v-if="commentRow.status === 2" class="preview-reason">
          <strong>驳回理由：</strong>{{ commentRow.auditRemark || '未填写' }}
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="bioDialog" title="编辑个人简介" width="480px">
      <el-input
        v-model="bioText"
        type="textarea"
        :autosize="{ minRows: 4, maxRows: 8 }"
        resize="none"
        maxlength="200"
        show-word-limit
        placeholder="一句话介绍这位用户，例如擅长什么菜系、常去的区域…"
      />
      <template #footer>
        <el-button @click="bioDialog = false">取消</el-button>
        <el-button type="primary" :loading="savingBio" @click="saveBio">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 12px;
  min-height: 52px;
}

.back {
  margin-left: auto;
  font-size: 14px;
  color: var(--muted);
  border: none;
  background: none;
  padding: 0;
  cursor: pointer;
  font-family: inherit;
}

.back:hover {
  color: var(--brand);
}

.target-link {
  margin-left: 6px;
  color: var(--ink);
  cursor: pointer;
  text-decoration: none;
}

.target-link:hover {
  text-decoration: underline;
}

.user {
  display: flex;
  align-items: center;
  gap: 14px;
}

.user img {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  object-fit: cover;
}

.user .name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
}

.bio-line {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 6px;
  max-width: 620px;
}

.bio-text {
  color: var(--muted);
  font-size: 14px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.head-tabs {
  display: flex;
  align-items: center;
  gap: 2px;
  height: 40px;
  margin: -8px -12px;
  padding: 0 12px;
}

.head-tabs button {
  height: 100%;
  padding: 0 10px;
  border: 0;
  background: transparent;
  font-family: inherit;
  font-size: 15px;
  font-weight: 600;
  color: var(--muted);
  cursor: pointer;
  position: relative;
}

.head-tabs button:hover,
.head-tabs button.active {
  color: var(--brand);
}

.head-tabs button.active::after {
  content: '';
  position: absolute;
  left: 10px;
  right: 10px;
  bottom: 0;
  height: 2px;
  border-radius: 2px;
  background: var(--brand);
}

.note-cell,
.comment-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.note-cell img {
  width: 62px;
  height: 46px;
  border-radius: 8px;
  object-fit: cover;
}

.content {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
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

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.tabs-wrap.is-loading {
  min-height: 400px;
}
</style>
