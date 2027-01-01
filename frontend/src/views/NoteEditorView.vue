<script setup>
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { fileApi, noteApi, shopApi } from '@/api'
import { clearNoteDraft, readNoteDraft, writeNoteDraft } from '@/utils/noteDraft'
import { guardEnter } from '@/utils/textarea'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const editId = route.params.id
const loading = ref(false)
const saving = ref(false)
const shops = ref([])
const uploading = ref(false)
const tagInput = ref('')
const restoredDraft = ref(false)

let draftTimer = null

const form = reactive({
  title: '',
  content: '',
  shopId: route.query.shopId ? Number(route.query.shopId) : null,
  type: 1,
  images: [],
  videoUrl: '',
  tags: []
})

async function loadShops() {
  const data = await shopApi.page({ page: 1, size: 100, sort: 'latest' })
  shops.value = data.records
}

async function loadNote() {
  if (!editId) return
  loading.value = true
  try {
    const note = await noteApi.detail(editId)
    if (!note.mine && !auth.isAdmin) {
      showError('只能编辑自己的探店笔记')
      router.replace('/me?tab=notes')
      return
    }
    Object.assign(form, {
      title: note.title,
      content: note.content,
      shopId: note.shopId,
      type: note.type || 1,
      images: note.images || [],
      videoUrl: note.videoUrl || '',
      tags: note.tags || []
    })
  } finally {
    loading.value = false
  }
}

async function uploadImage(option) {
  uploading.value = true
  try {
    const data = await fileApi.upload(option.file)
    form.images.push(data.url)
  } finally {
    uploading.value = false
  }
}

async function uploadVideo(option) {
  uploading.value = true
  try {
    const data = await fileApi.upload(option.file)
    form.videoUrl = data.url
    showSuccess('视频已上传')
  } finally {
    uploading.value = false
  }
}

function removeImage(index) {
  form.images.splice(index, 1)
}

function addTag() {
  const value = tagInput.value.trim()
  if (value && !form.tags.includes(value) && form.tags.length < 6) {
    form.tags.push(value)
  }
  tagInput.value = ''
}

function removeTag(tag) {
  form.tags = form.tags.filter((item) => item !== tag)
}

async function submit() {
  if (!form.title.trim()) return showWarning('请输入标题')
  if (!form.content.trim()) return showWarning('写点探店内容吧')
  if (form.type === 1 && !form.images.length) return showWarning('请至少上传一张探店图片')
  if (form.type === 2 && !form.videoUrl) return showWarning('请上传探店短视频')
  saving.value = true
  try {
    const payload = {
      title: form.title.trim(),
      content: form.content,
      shopId: form.shopId || null,
      type: form.type,
      images: form.images,
      cover: form.images[0] || '',
      videoUrl: form.type === 2 ? form.videoUrl : '',
      tags: form.tags
    }
    if (editId) {
      const updated = await noteApi.update(editId, payload)
      showSuccess(updated?.status === 0 ? '已保存，内容含需复核信息，审核通过后展示' : '已保存')
    } else {
      const created = await noteApi.create(payload)
      clearNoteDraft()
      showSuccess(created?.status === 0 ? '发布成功，内容已转人工复核，通过后公开展示' : '发布成功，已公开展示')
    }
  router.push('/me?tab=notes')
  } finally {
    saving.value = false
  }
}

// 未发布的图文/视频内容暂存在内存中：站内切换页面后回来可继续编辑，刷新网页即清空
function saveDraft() {
  if (editId) return
  clearTimeout(draftTimer)
  draftTimer = setTimeout(() => {
    const empty = !form.title.trim() && !form.content.trim() && !form.images.length && !form.videoUrl && !form.tags.length
    if (empty) {
      clearNoteDraft()
      return
    }
    writeNoteDraft({
      title: form.title,
      content: form.content,
      shopId: form.shopId,
      type: form.type,
      images: form.images,
      videoUrl: form.videoUrl,
      tags: form.tags,
      savedAt: Date.now()
    })
  }, 400)
}

function restoreDraft() {
  if (editId) return
  try {
    const draft = readNoteDraft()
    if (!draft) return
    const hasContent = (draft.title || '').trim() || (draft.content || '').trim() || (draft.images || []).length || draft.videoUrl
    if (!hasContent) return
    Object.assign(form, {
      title: draft.title || '',
      content: draft.content || '',
      shopId: draft.shopId || null,
      type: draft.type === 2 ? 2 : 1,
      images: draft.images || [],
      videoUrl: draft.videoUrl || '',
      tags: draft.tags || []
    })
    restoredDraft.value = true
    showInfo('已恢复上次未发布的探店内容')
  } catch {
    clearNoteDraft()
  }
}

watch(form, saveDraft, { deep: true })

onMounted(async () => {
  if (editId && auth.user && !['CREATOR', 'ADMIN'].includes(auth.user.role)) {
    showError('重新申请成为探店创作者后才能编辑笔记')
    router.replace('/creator')
    return
  }
  await loadShops()
  await loadNote()
  restoreDraft()
})
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="container editor">
      <div class="head">
        <div>
          <h1 class="display">{{ editId ? '编辑探店笔记' : '发布探店笔记' }}</h1>
    <p class="muted">真实、具体的体验最容易打动人。发布后系统自动审核，含违规词的内容会转人工复核。</p>
        </div>
        <span v-if="restoredDraft" class="draft-hint">草稿已恢复</span>
      </div>

      <div class="panel">
        <el-form label-position="top">
          <div class="type-row">
            <span class="label">内容形式</span>
            <el-radio-group v-model="form.type">
              <el-radio-button :value="1">图文笔记</el-radio-button>
              <el-radio-button :value="2">短视频</el-radio-button>
            </el-radio-group>
          </div>

          <el-form-item label="标题" required>
            <el-input v-model="form.title" maxlength="100" show-word-limit size="large" placeholder="一句话说清这家店最值得吃的理由" />
          </el-form-item>

          <el-form-item label="关联店铺">
            <el-select v-model="form.shopId" filterable clearable placeholder="选择这家店（可不选）" style="width: 100%">
              <el-option v-for="shop in shops" :key="shop.id" :label="`${shop.name} · ${shop.region}`" :value="shop.id" />
            </el-select>
          </el-form-item>

          <el-form-item label="探店正文" required>
            <el-input
              v-model="form.content"
              type="textarea"
              :autosize="{ minRows: 10 }"
              resize="none"
              maxlength="5000"
              show-word-limit
              @keydown="guardEnter"
              placeholder="点什么菜、味道如何、环境与服务怎么样、人均多少、有什么避坑建议…"
            />
          </el-form-item>

          <el-form-item v-if="form.type === 1" label="探店图片">
            <div class="upload-grid">
              <div v-for="(img, index) in form.images" :key="img" class="upload-item">
                <img :src="img" alt="upload" />
                <span class="remove" @click="removeImage(index)">×</span>
                <span v-if="index === 0" class="cover-badge">封面</span>
              </div>
              <el-upload
                v-if="form.images.length < 9"
                :show-file-list="false"
                :http-request="uploadImage"
                accept="image/*"
                multiple
              >
                <div class="upload-btn">
                  <el-icon><Plus /></el-icon>
                  <span>{{ uploading ? '上传中…' : '添加图片' }}</span>
                </div>
              </el-upload>
            </div>
            <div class="muted" style="font-size: 14px; margin-top: 8px">最多 9 张，第一张作为封面。</div>
          </el-form-item>

          <el-form-item v-else label="探店短视频">
            <div v-if="form.videoUrl" class="video-preview">
              <video :src="form.videoUrl" controls />
              <el-button text type="danger" @click="form.videoUrl = ''">重新上传</el-button>
            </div>
            <el-upload v-else :show-file-list="false" :http-request="uploadVideo" accept="video/*">
              <div class="upload-btn video">
                <el-icon><VideoCamera /></el-icon>
            <span>{{ uploading ? '上传中…' : '上传视频（mp4/webm/mov，大小不限）' }}</span>
              </div>
            </el-upload>
          </el-form-item>

          <el-form-item label="话题标签">
            <div class="tag-editor">
              <span v-for="tag in form.tags" :key="tag" class="tag">
                # {{ tag }}
                <a @click="removeTag(tag)">×</a>
              </span>
              <el-input
                v-model="tagInput"
                placeholder="输入后回车添加，最多 6 个"
                style="width: 230px"
                @keyup.enter="addTag"
              />
            </div>
          </el-form-item>

          <div class="submit-row">
            <el-button type="primary" size="large" :loading="saving" @click="submit">
              {{ editId ? '保存修改' : '发布笔记' }}
            </el-button>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.editor {
  max-width: 900px;
}

.head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 22px;
}

.head h1 {
  margin: 0 0 6px;
  font-size: 32px;
}

.draft-hint {
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(184, 134, 11, 0.12);
  color: #8a6106;
  font-size: 14px;
}

.head p {
  margin: 0;
  font-size: 15px;
}

.type-row {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 20px;
}

.type-row .label {
  color: var(--muted);
  font-size: 15px;
}

.upload-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.upload-item {
  position: relative;
  width: 110px;
  height: 110px;
  border-radius: 12px;
  overflow: hidden;
}

.upload-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.upload-item .remove {
  position: absolute;
  right: 4px;
  top: 4px;
  width: 20px;
  height: 20px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  font-size: 16px;
  cursor: pointer;
}

.cover-badge {
  position: absolute;
  left: 0;
  bottom: 0;
  padding: 2px 8px;
  background: var(--brand);
  color: #fff;
  font-size: 13px;
  border-top-right-radius: 8px;
}

.upload-btn {
  width: 110px;
  height: 110px;
  border: 1px dashed var(--line);
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: var(--muted);
  font-size: 14px;
  background: #fcf8f3;
  cursor: pointer;
}

.upload-btn:hover {
  border-color: var(--brand);
  color: var(--brand);
}

.upload-btn.video {
  width: 320px;
  height: 110px;
  flex-direction: row;
  font-size: 15px;
}

.video-preview video {
  width: 360px;
  border-radius: 12px;
  background: #000;
}

.tag-editor {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-editor .tag a {
  cursor: pointer;
  margin-left: 2px;
}

.submit-row {
  display: flex;
  justify-content: flex-end;
  padding-top: 8px;
  border-top: 1px dashed var(--line);
}
</style>
