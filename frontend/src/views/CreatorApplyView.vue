<script setup>
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import { creatorApi, userApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import RoleTag from '@/components/RoleTag.vue'
import { guardEnter } from '@/utils/textarea'

const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const latest = ref(null)
const demote = ref(null)
const submitting = ref(false)
const form = reactive({ realName: '', phone: '', intro: '', works: '' })

const statusText = { 0: '审核中', 1: '已通过', 2: '未通过' }
const isCreator = computed(() => auth.user?.role === 'CREATOR' || auth.user?.role === 'ADMIN')

async function load() {
  try {
    await auth.fetchMe()
    if (auth.user?.role === 'USER') {
      const [apply, notice] = await Promise.all([creatorApi.latest(), userApi.roleNotice()])
      latest.value = apply
      demote.value = notice?.lastDemote || null
    }
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!form.realName.trim()) return showWarning('请输入真实姓名')
  if (!/^1\d{10}$/.test(form.phone)) return showWarning('请输入正确的手机号')
  submitting.value = true
  try {
    latest.value = await creatorApi.apply({ ...form })
    showSuccess('申请已提交，请等待平台审核')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page" v-loading="loading">
    <div v-if="isCreator" class="creator-center-wrap">
      <div class="container creator">
      <div class="intro">
        <span class="tag">CREATOR CENTER</span>
        <h1 class="display">{{ auth.user?.role === 'ADMIN' ? '平台管理账号' : '创作者中心' }}</h1>
        <p>
          你已通过平台认证，可以继续发布探店图文与短视频内容。
          认证身份长期有效，持续更新优质内容会获得更多推荐与曝光。
        </p>
        <ul>
          <li><strong>01</strong> 发布图文与短视频探店内容</li>
          <li><strong>02</strong> 内容进入推荐池，获得稳定曝光</li>
          <li><strong>03</strong> 在个人主页查看浏览、点赞与收藏数据</li>
        </ul>
      </div>

      <div class="panel form-panel is-static">
        <div class="center-head">
          <img :src="auth.user?.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
          <div>
            <div class="center-name">
              <strong>{{ auth.user?.nickname }}</strong>
              <RoleTag :role="auth.user?.role" />
            </div>
            <p class="muted">
              已认证 · 加入于 {{ (auth.user?.createTime || '').slice(0, 10) }}
            </p>
          </div>
        </div>
        <div class="center-stats">
          <div><strong>{{ auth.user?.noteCount || 0 }}</strong><span>探店笔记</span></div>
            <div><strong>{{ auth.user?.commentCount || 0 }}</strong><span>收到评论</span></div>
          <div><strong>{{ auth.user?.favoriteShopCount || 0 }}</strong><span>收藏店铺</span></div>
        </div>
        <div class="center-actions">
          <el-button type="primary" round @click="router.push('/notes/new')">发布探店</el-button>
          <el-button round @click="router.push('/me')">我的笔记</el-button>
          <el-button round plain @click="router.push(`/users/${auth.user?.id}`)">个人主页</el-button>
        </div>
        <p class="muted tip">认证身份长期有效；如内容违反社区规范，平台会暂停认证权益。</p>
      </div>

      <section class="creator-cta">
        <div class="cta-text">
          <h3>保持更新，让更多人看到你的城市味觉</h3>
          <ul>
            <li>发布图文与短视频探店内容</li>
            <li>获得平台推荐位与稳定曝光</li>
            <li>查看内容浏览、点赞与收藏数据</li>
          </ul>
        </div>
        <el-button class="cta-btn" round size="large" @click="router.push('/notes/new')">
          写一篇探店
        </el-button>
      </section>
      </div>
    </div>

    <div v-else class="container creator">
      <div class="intro">
        <span class="tag">CREATOR PROGRAM</span>
        <h1 class="display">成为探店创作者</h1>
        <p>
          如果你长期记录本地美食、熟悉街头巷尾的小店，欢迎申请成为食迹认证创作者。
          通过审核后可以发布图文与短视频探店内容，获得平台推荐位与稳定曝光。
        </p>
        <ul>
          <li><strong>01</strong> 提交真实身份与创作经历</li>
          <li><strong>02</strong> 平台在一个工作日内完成审核</li>
          <li><strong>03</strong> 通过后解锁内容发布与数据看板</li>
        </ul>
      </div>

      <div v-if="demote && auth.user?.role === 'USER'" class="demote-tip">
        <strong>你的探店创作者权限已被收回</strong>
        <p>降级原因：{{ demote.reason || '平台调整' }}。你可以补充材料后重新提交申请。</p>
      </div>

      <div
        class="panel form-panel"
        :class="{
          'is-static': auth.user?.role === 'CREATOR' || auth.user?.role === 'ADMIN' || (latest && latest.status === 0),
          'is-reject': latest && latest.status === 2
        }"
      >
        <template v-if="auth.user?.role === 'CREATOR' || auth.user?.role === 'ADMIN'">
          <el-result icon="success" title="你已经是认证创作者" sub-title="可以直接发布探店图文与短视频内容。">
            <template #extra>
              <el-button type="primary" round @click="router.push('/notes/new')">去发布探店</el-button>
            </template>
          </el-result>
        </template>

        <template v-else-if="latest && latest.status === 0">
          <el-result icon="info" title="申请审核中" :sub-title="`提交时间：${latest.createTime}，请耐心等待平台审核。`">
            <template #extra>
              <el-button round @click="router.push('/')">先去逛逛</el-button>
            </template>
          </el-result>
        </template>

        <template v-else>
          <div v-if="latest && latest.status === 2" class="reject-tip">
            上次申请未通过：{{ latest.auditRemark || '资料不完整' }}，可修改后重新提交。
          </div>
          <h3>{{ latest ? '重新提交申请' : '填写申请资料' }}</h3>
          <el-form label-position="top">
            <div class="form-grid">
              <el-form-item label="真实姓名" required>
                <el-input v-model="form.realName" maxlength="20" placeholder="用于身份核验" />
              </el-form-item>
              <el-form-item label="联系电话" required>
                <el-input v-model="form.phone" maxlength="11" placeholder="11 位手机号" />
              </el-form-item>
            </div>
            <el-form-item label="创作经历">
              <el-input
                v-model="form.intro"
                type="textarea"
                :rows="latest && latest.status === 2 ? 2 : 3"
                maxlength="500"
                show-word-limit
                placeholder="简单介绍你的探店经历、擅长菜系、更新频率等"
              />
            </el-form-item>
            <el-form-item label="作品链接">
            <el-input
              v-model="form.works"
              type="textarea"
              :autosize="{ minRows: 2 }"
              resize="none"
              maxlength="500"
              placeholder="可填写主页、相册或过往作品链接，每行一个"
              @keydown="guardEnter"
            />
            </el-form-item>
            <el-button type="primary" size="large" style="width: 100%" :loading="submitting" @click="submit">
              提交申请
            </el-button>
          </el-form>
          <p class="muted tip">提交后资料仅用于平台审核，不会公开展示。</p>
        </template>
      </div>

      <section class="creator-faq">
        <div class="faq-item">
          <strong>审核未通过怎么办？</strong>
          <p>本页会显示驳回原因，按提示补充资料后可重新提交申请。</p>
        </div>
        <div class="faq-item">
          <strong>需要准备什么资料？</strong>
          <p>真实姓名、常用手机号，以及能证明创作经历的作品链接。</p>
        </div>
        <div class="faq-item">
          <strong>通过后可以发布什么？</strong>
          <p>探店图文与短视频，可关联店铺、添加菜系与人均等标签。</p>
        </div>
      </section>

      <section class="creator-cta">
        <div class="cta-text">
          <h3>通过审核后，你可以</h3>
          <ul>
            <li>发布图文与短视频探店内容</li>
            <li>获得平台推荐位与稳定曝光</li>
            <li>查看内容浏览、点赞与收藏数据</li>
          </ul>
        </div>
        <el-button class="cta-btn" round size="large" @click="router.push('/notes')">
          先看看别人的探店笔记
        </el-button>
      </section>
    </div>
  </div>
</template>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  flex: 1 1 auto;
}

.creator {
  display: grid;
  grid-template-columns: 1fr 1.05fr;
  gap: 46px;
  align-items: start;
  align-content: space-between;
  flex: 1 1 auto;
  padding-top: 20px;
}

.creator-center-wrap {
  display: flex;
  flex-direction: column;
  flex: 1 1 auto;
}

.center-head {
  display: flex;
  align-items: center;
  gap: 16px;
  padding-bottom: 18px;
  border-bottom: 1px dashed var(--line);
}

.center-head img {
  width: 68px;
  height: 68px;
  border-radius: 50%;
  object-fit: cover;
}

.center-name {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 4px;
}

.center-name strong {
  font-size: 20px;
}

.center-head p {
  margin: 0;
  font-size: 14px;
}

.center-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin: 20px 0;
}

.center-stats div {
  padding: 14px 16px;
  border-radius: 14px;
  background: #fdf7f1;
  text-align: center;
}

.center-stats strong {
  display: block;
  font-size: 22px;
  font-family: 'Songti SC', serif;
}

.center-stats span {
  color: var(--muted);
  font-size: 13px;
}

.center-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.creator-cta {
  grid-column: 1 / -1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
  padding: 26px 34px;
  border-radius: 18px;
  color: #fff;
  background: linear-gradient(120deg, #e2552f 0%, #ef7d4b 55%, #f2a06b 100%);
  box-shadow: 0 18px 34px -26px rgba(190, 70, 30, 0.9);
}

.creator-faq {
  grid-column: 1 / -1;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.faq-item {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 16px 18px;
}

.faq-item strong {
  display: block;
  font-size: 16px;
  margin-bottom: 6px;
}

.faq-item p {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.7;
  color: var(--ink-2);
}

.creator-cta h3 {
  margin: 0 0 12px;
  font-size: 20px;
  color: #fff;
}

.creator-cta ul {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 26px;
  list-style: none;
  padding: 0;
  margin: 0;
  font-size: 14.5px;
  color: rgba(255, 255, 255, 0.9);
}

.creator-cta li {
  position: relative;
  padding-left: 14px;
}

.creator-cta li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.75);
  transform: translateY(-50%);
}

.cta-btn {
  flex: 0 0 auto;
  border: none;
  color: var(--brand);
  background: #fff;
  font-weight: 600;
}

.intro h1 {
  font-size: 44px;
  margin: 18px 0;
}

.intro p {
  color: var(--ink-2);
  line-height: 1.9;
}

.intro ul {
  list-style: none;
  padding: 0;
  margin: 30px 0 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.intro li {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 18px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 14px;
  font-size: 16px;
}

.intro li strong {
  color: var(--brand);
  font-family: 'Songti SC', serif;
  font-size: 18px;
}

.form-panel {
  padding: 30px;
  /* 与“审核中”面板同高，提交前后模块尺寸不变 */
  min-height: 448px;
}

.form-panel.is-static {
  align-self: stretch;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.form-panel.is-static :deep(.el-result) {
  margin: 0;
}

.form-panel h3 {
  margin: 0 0 14px;
  font-size: 20px;
}

.form-panel :deep(.el-form-item) {
  margin-bottom: 10px;
}

.form-panel .tip {
  margin: 8px 0 0;
}

.demote-tip {
  grid-column: 1 / -1;
  order: -1;
  padding: 16px 22px;
  border-radius: 14px;
  background: #fff4f0;
  border: 1px solid #f3d3c5;
  color: #9a3412;
}

.demote-tip strong {
  font-size: 16px;
}

.demote-tip p {
  margin: 8px 0 0;
  font-size: 15px;
  line-height: 1.7;
  color: #7c2d12;
}

.reject-tip {
  padding: 7px 12px;
  border-radius: 10px;
  background: #fff1f0;
  color: #b91c1c;
  font-size: 14px;
  line-height: 1.5;
  margin-bottom: 8px;
}

/* 驳回状态内容较多，收紧间距，保持面板与其他状态同为 448px */
.form-panel.is-reject {
  padding-top: 20px;
  padding-bottom: 20px;
}

.form-panel.is-reject h3 {
  margin-bottom: 10px;
}

.form-panel.is-reject :deep(.el-form-item) {
  margin-bottom: 8px;
}

.tip {
  font-size: 14px;
  text-align: center;
  margin: 12px 0 0;
}

@media (max-width: 900px) {
  .page {
    display: block;
  }

  .creator {
    grid-template-columns: 1fr;
    align-content: normal;
  }

  .creator-cta {
    flex-direction: column;
    align-items: flex-start;
    padding: 22px;
  }

  .creator-faq {
    grid-template-columns: 1fr;
  }
}
</style>
