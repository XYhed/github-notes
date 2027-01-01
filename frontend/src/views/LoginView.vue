<script setup>
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const data = await auth.login({ ...form })
    showSuccess(`欢迎回来，${data.user.nickname}`)
    const notice = data.roleNotice
    // 先进入首页，再弹窗告知角色变更
    await goHome()
    if (notice) {
      auth.roleNotice = notice
    }
  } finally {
    loading.value = false
  }
}

function goHome() {
  return router.replace(route.query.redirect || (auth.user?.role === 'ADMIN' ? '/admin' : '/'))
}

const demos = [
  { label: '管理员', username: 'admin' },
  { label: '探店创作者', username: 'arong' },
  { label: '美食爱好者', username: 'xiaoyu' }
]

function fill(username) {
  form.username = username
  form.password = '123456'
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-visual">
      <router-link to="/" class="back">← 返回首页</router-link>
      <div class="visual-content">
        <span class="tag" style="background: rgba(255, 255, 255, 0.16); color: #ffd9a8">FOODIE TRAIL</span>
        <h1 class="display">一座城市的味道，<br />从一条街开始。</h1>
        <p>登录后可以收藏店铺、点赞探店笔记、发布真实评价，也可以申请成为创作者，把你的私藏小店分享给更多人。</p>
        <div class="demo-list">
          <span class="muted">演示账号（密码均为 123456）：</span>
          <div class="demo-btns">
            <el-button v-for="demo in demos" :key="demo.username" size="small" round @click="fill(demo.username)">
              {{ demo.label }} · {{ demo.username }}
            </el-button>
          </div>
        </div>
      </div>
      <div class="visual-footer">© 2026 食迹 · 本地特色美食探店平台</div>
    </div>

    <div class="auth-form-wrap">
      <div class="auth-form">
        <h2 class="display">登录账号</h2>
        <p class="muted">继续你的美食探索之旅</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
          <el-form-item label="账号" prop="username">
            <el-input v-model="form.username" size="large" placeholder="用户名" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" size="large" type="password" show-password placeholder="密码" @keyup.enter="submit" />
          </el-form-item>
          <el-button type="primary" size="large" style="width: 100%; margin-top: 8px" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form>
        <div class="auth-switch">
          还没有账号？<router-link to="/register">游客注册</router-link>
          <span class="divider">·</span>
          <router-link to="/register/creator">创作者入驻</router-link>
        </div>
      </div>
    </div>

  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  background: var(--cream);
}

.auth-visual {
  position: relative;
  padding: 42px 54px;
  color: #fff;
  background: radial-gradient(circle at 80% 0%, #7a3418, transparent 55%),
    linear-gradient(150deg, #241209, #4a2110 45%, #a5391b);
  display: flex;
  flex-direction: column;
}

.back {
  color: rgba(255, 255, 255, 0.7);
  font-size: 15px;
}

.visual-content {
  margin: auto 0;
  max-width: 480px;
}

.visual-content h1 {
  font-size: clamp(32px, 4vw, 46px);
  line-height: 1.35;
  margin: 20px 0 18px;
}

.visual-content p {
  color: rgba(255, 255, 255, 0.72);
  line-height: 1.9;
}

.demo-list {
  margin-top: 34px;
  font-size: 14px;
}

.demo-btns {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.demo-btns .el-button {
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.25);
  color: #fff;
}

.demo-btns .el-button:hover {
  background: rgba(255, 255, 255, 0.22);
  border-color: rgba(255, 255, 255, 0.4);
  color: #fff;
}

.visual-footer {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.4);
  letter-spacing: 1px;
}

.auth-form-wrap {
  display: grid;
  place-items: center;
  padding: 40px;
}

.auth-form {
  width: min(380px, 100%);
}

.auth-form h2 {
  margin: 0 0 6px;
  font-size: 30px;
}

.auth-form > p {
  margin: 0 0 26px;
  font-size: 15px;
}

.auth-switch {
  margin-top: 22px;
  font-size: 15px;
  color: var(--muted);
  text-align: center;
}

.auth-switch a {
  color: var(--brand);
  font-weight: 600;
}

.auth-switch .divider {
  margin: 0 8px;
  color: var(--line);
}

@media (max-width: 900px) {
  .auth-page {
    grid-template-columns: 1fr;
  }
  .auth-visual {
    display: none;
  }
}
</style>
