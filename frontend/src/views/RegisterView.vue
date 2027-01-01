<script setup>
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({ username: '', nickname: '', phone: '', password: '', confirm: '' })

const rules = {
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '4-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  phone: [{ pattern: /^$|^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度 6-20 位', trigger: 'blur' }
  ],
  confirm: [
    {
      validator: (rule, value, callback) => {
        if (value !== form.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const user = await auth.register({
      username: form.username,
      nickname: form.nickname,
      phone: form.phone,
      password: form.password
    })
    showSuccess(`注册成功，欢迎你，${user.nickname}`)
    router.replace('/')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-visual">
      <router-link to="/" class="back">← 返回首页</router-link>
      <div class="visual-content">
        <span class="tag" style="background: rgba(255, 255, 255, 0.16); color: #ffd9a8">JOIN US</span>
        <h1 class="display">把好吃的，<br />留在这座城市的地图上。</h1>
        <p>
          注册成为食迹普通游客，收藏想去的店、记录吃过的味道、发表真实评价。
          如果你想持续分享探店内容，需要另外申请创作者认证。
        </p>
        <ul class="perks">
          <li>✓ 收藏店铺与探店笔记，随时回看</li>
          <li>✓ 打卡评分，发表真实评价</li>
          <li>✓ 需要发布探店内容时，再申请创作者认证</li>
        </ul>
      </div>
      <div class="visual-footer">© 2026 食迹 · 本地特色美食探店平台</div>
    </div>

    <div class="auth-form-wrap">
      <div class="auth-form">
        <div class="role-switch">
          <span class="role-item active">游客注册</span>
          <router-link class="role-item" to="/register/creator">创作者入驻</router-link>
        </div>
        <h2 class="display">创建游客账号</h2>
        <p class="muted">几十秒完成注册，开始记录你的味觉地图</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="账号" prop="username">
            <el-input v-model="form.username" size="large" placeholder="4-20 位字母、数字或下划线" />
          </el-form-item>
          <el-form-item label="昵称" prop="nickname">
            <el-input v-model="form.nickname" size="large" placeholder="展示给其他食客的名字" />
          </el-form-item>
          <el-form-item label="手机号（选填）" prop="phone">
            <el-input v-model="form.phone" size="large" placeholder="用于接收平台通知" />
          </el-form-item>
          <div class="form-grid">
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" size="large" type="password" show-password placeholder="6-20 位" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirm">
              <el-input v-model="form.confirm" size="large" type="password" show-password placeholder="再输入一次" />
            </el-form-item>
          </div>
          <el-button type="primary" size="large" style="width: 100%; margin-top: 8px" :loading="loading" @click="submit">
            注 册
          </el-button>
        </el-form>
        <div class="auth-switch">
          已有账号？<router-link to="/login">直接登录</router-link>
        </div>
        <div class="creator-entry">
          <div>
            <strong>想发布探店内容？</strong>
            <span>创作者注册需提交资质并等待平台审核。</span>
          </div>
          <el-button round @click="router.push('/register/creator')">创作者入驻</el-button>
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
  padding: 42px 54px;
  color: #fff;
  background: radial-gradient(circle at 15% 10%, #8a3c1c, transparent 55%),
    linear-gradient(160deg, #241209, #4a2110 45%, #a5391b);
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
  font-size: clamp(30px, 4vw, 44px);
  line-height: 1.35;
  margin: 20px 0 18px;
}

.visual-content p {
  color: rgba(255, 255, 255, 0.72);
  line-height: 1.9;
}

.perks {
  list-style: none;
  padding: 0;
  margin: 28px 0 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  color: rgba(255, 255, 255, 0.85);
  font-size: 16px;
}

.visual-footer {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.4);
}

.auth-form-wrap {
  display: grid;
  place-items: center;
  padding: 40px;
}

.auth-form {
  width: min(440px, 100%);
}

.role-switch {
  display: inline-flex;
  padding: 4px;
  gap: 4px;
  margin-bottom: 22px;
  border-radius: 999px;
  background: #f0e6da;
}

.role-item {
  padding: 8px 18px;
  border-radius: 999px;
  font-size: 15px;
  color: var(--ink-2);
  transition: all 0.18s ease;
}

.role-item.active {
  background: #fff;
  color: var(--brand);
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(80, 45, 20, 0.12);
}

.auth-form h2 {
  margin: 0 0 6px;
  font-size: 30px;
}

.auth-form > p {
  margin: 0 0 22px;
  font-size: 15px;
}

.auth-switch {
  margin-top: 20px;
  font-size: 15px;
  color: var(--muted);
  text-align: center;
}

.auth-switch a {
  color: var(--brand);
  font-weight: 600;
}

.creator-entry {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px dashed var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.creator-entry strong {
  display: block;
  font-size: 15px;
  color: var(--ink);
}

.creator-entry span {
  display: block;
  margin-top: 4px;
  font-size: 14px;
  color: var(--muted);
  line-height: 1.6;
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
