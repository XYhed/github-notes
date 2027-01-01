<template>
  <div class="content" v-loading="loading">
    <div class="page-head">
      <div>
        <div class="title">编辑探店笔记</div>
        <div class="muted">后台可直接修改笔记内容，保存后立即生效；含违规词的内容会自动转待审核。</div>
      </div>
      <div class="head-ops">
        <el-button @click="goBack">返回列表</el-button>
        <el-button v-if="noteId" @click="openFront">查看前台</el-button>
      </div>
    </div>

    <div class="panel" v-if="loaded">
      <div class="meta-row">
        <span class="muted">作者：{{ author || '—' }}</span>
        <span class="muted">浏览 {{ form.viewCount }} · 点赞 {{ form.likeCount }} · 收藏 {{ form.favoriteCount }}</span>
      </div>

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
            :autosize="{ minRows: 12 }"
            resize="none"
            maxlength="5000"
            show-word-limit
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
            <el-upload v-if="form.images.length < 9" :show-file-list="false" :http-request="uploadImage" accept="image/*" multiple>
              <div class="upload-btn">
                <el-icon><Plus /></el-icon>
                <span>{{ uploading ? '上传中…' : '添加图片' }}</span>
              </div>
            </el-upload>
          </div>
          <div class="muted tip">最多 9 张，第一张作为封面。</div>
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
            <el-input v-model="tagInput" placeholder="输入后回车添加，最多 6 个" style="width: 240px" @keyup.enter="addTag" />
          </div>
        </el-form-item>

        <el-form-item label="平台精选">
          <div class="featured-line">
            <el-switch v-model="form.featured" :active-value="1" :inactive-value="0" />
            <span class="muted">开启后，该笔记封面显示“平台精选”金标，并在探店笔记页优先展示</span>
          </div>
        </el-form-item>

        <div class="submit-row">
          <el-button type="primary" size="large" :loading="saving" @click="submit">保存修改</el-button>
          <el-button size="large" @click="goBack">取消</el-button>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { fileApi, noteApi, shopApi } from '@/api'
import { showSuccess, showWarning } from '@/utils/message'

const route = useRoute()
const router = useRouter()

const noteId = route.params.id
const loading = ref(false)
const loaded = ref(false)
const saving = ref(false)
const uploading = ref(false)
const shops = ref([])
const author = ref('')
const tagInput = ref('')

const form = reactive({
  title: '',
  content: '',
  shopId: null,
  type: 1,
  images: [],
  videoUrl: '',
  tags: [],
  featured: 0,
  viewCount: 0,
  likeCount: 0,
  favoriteCount: 0
})

async function loadShops() {
  const data = await shopApi.page({ page: 1, size: 100, sort: 'latest' })
  shops.value = data.records
}

async function loadNote() {
  loading.value = true
  try {
    const note = await noteApi.detail(noteId)
    Object.assign(form, {
      title: note.title || '',
      content: note.content || '',
      shopId: note.shopId || null,
      type: note.type || 1,
      images: note.images || [],
      videoUrl: note.videoUrl || '',
      tags: note.tags || [],
      featured: note.featured || 0,
      viewCount: note.viewCount || 0,
      likeCount: note.likeCount || 0,
      favoriteCount: note.favoriteCount || 0
    })
    author.value = note.author?.nickname || note.nickname || ''
    loaded.value = true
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
  if (value && !form.tags.includes(value) && form.tags.length < 6) form.tags.push(value)
  tagInput.value = ''
}

function removeTag(tag) {
  form.tags = form.tags.filter((item) => item !== tag)
}

function goBack() {
  router.push('/admin/notes')
}

function openFront() {
  window.open(`/notes/${noteId}`, '_blank')
}

async function submit() {
  if (!form.title.trim()) return showWarning('请输入标题')
  if (!form.content.trim()) return showWarning('写点探店内容吧')
  if (form.type === 1 && !form.images.length) return showWarning('请至少保留一张探店图片')
  if (form.type === 2 && !form.videoUrl) return showWarning('请上传探店短视频')
  saving.value = true
  try {
    const updated = await noteApi.update(noteId, {
      title: form.title.trim(),
      content: form.content,
      shopId: form.shopId || null,
      type: form.type,
      images: form.images,
      cover: form.images[0] || '',
      videoUrl: form.type === 2 ? form.videoUrl : '',
      tags: form.tags,
      featured: form.featured
    })
    showSuccess(updated?.status === 0 ? '已保存，内容含需复核信息，审核通过后展示' : '已保存')
    router.push('/admin/notes')
  } finally {
    saving.value = false
  }
}

loadShops()
loadNote()
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 22px 24px 0;
}
.title {
  font-family: var(--font-display);
  font-size: 22px;
  color: var(--ink);
}
.head-ops {
  display: flex;
  gap: 10px;
}
.panel {
  margin: 18px 24px 24px;
  padding: 24px 26px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
}
.meta-row {
  display: flex;
  gap: 18px;
  padding-bottom: 16px;
  margin-bottom: 18px;
  border-bottom: 1px dashed var(--line);
  font-size: 14px;
}
.type-row {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 18px;
}
.type-row .label {
  font-size: 15px;
  color: var(--ink-soft);
}
.upload-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.upload-item,
.upload-btn {
  width: 118px;
  height: 88px;
  border-radius: 10px;
  overflow: hidden;
}
.upload-item {
  position: relative;
  border: 1px solid var(--line);
}
.upload-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.upload-item .remove {
  position: absolute;
  top: 4px;
  right: 6px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  text-align: center;
  line-height: 19px;
  font-size: 13px;
  cursor: pointer;
}
.cover-badge {
  position: absolute;
  left: 0;
  bottom: 0;
  padding: 2px 8px;
  font-size: 12px;
  color: #fff;
  background: var(--brand);
  border-top-right-radius: 8px;
}
.upload-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  border: 1px dashed var(--line);
  color: var(--ink-soft);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}
.upload-btn:hover {
  border-color: var(--brand);
  color: var(--brand);
}
.video-preview {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.video-preview video {
  width: 420px;
  max-width: 100%;
  border-radius: 12px;
  background: #000;
}
.tip {
  margin-top: 8px;
  font-size: 13px;
}
.tag-editor {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.tag-editor .tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 999px;
  background: #fdeee6;
  color: var(--brand);
  font-size: 13px;
}
.tag-editor .tag a {
  cursor: pointer;
  color: var(--brand);
}
.submit-row {
  display: flex;
  gap: 12px;
  margin-top: 26px;
  padding-top: 20px;
  border-top: 1px solid var(--line);
}
.featured-line {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
