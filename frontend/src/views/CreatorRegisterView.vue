<script setup>
import { showSuccess, showError, showWarning, showInfo } from '@/utils/message'
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import { guardEnter } from '@/utils/textarea'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  nickname: '',
  password: '',
  confirm: '',
  realName: '',
  phone: '',
  intro: '',
  works: ''
})

const rules = {
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '4-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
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
  ],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ]
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const user = await auth.registerCreator({
      username: form.username,
      nickname: form.nickname,
      password: form.password,
      realName: form.realName,
      phone: form.phone,
      intro: form.intro,
      works: form.works
    })
    showSuccess(`注册成功，${user.nickname}，创作者申请已提交审核`)
    router.replace('/creator')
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
        <span class="tag" style="background: rgba(255, 255, 255, 0.16); color: #ffd9a8">CREATOR PROGRAM</span>
        <h1 class="display">把你的私藏小店，<br />分享给整座城市。</h1>
        <p>
          创作者账号需要平台审核。提交账号与资质信息后，平台会在一个工作日内完成核验，
          审核期间可以像普通游客一样浏览、收藏与评价。
        </p>
        <ul class="perks">
          <li>01 注册账号并提交真实身份与创作经历</li>
          <li>02 平台核验资料，结果可在创作者中心查看</li>
          <li>03 审核通过后解锁探店内容发布与数据看板</li>
        </ul>
      </div>
      <div class="visual-footer">© 2026 食迹 · 本地特色美食探店平台</div>
    </div>

    <div class="auth-form-wrap">
      <div class="auth-form">
        <div class="role-switch">
          <router-link class="role-item" to="/register">游客注册</router-link>
          <span class="role-item active">创作者入驻</span>
        </div>
        <h2 class="display">创作者入驻</h2>
        <p class="muted">注册后自动提交审核，通过后获得创作者认证标识与专属主页</p>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <div class="form-grid">
            <el-form-item label="账号" prop="username">
              <el-input v-model="form.username" size="large" placeholder="4-20 位字母、数字或下划线" />
            </el-form-item>
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model="form.nickname" size="large" placeholder="展示给其他食客的名字" />
            </el-form-item>
          </div>
          <div class="form-grid">
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" size="large" type="password" show-password placeholder="6-20 位" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirm">
              <el-input v-model="form.confirm" size="large" type="password" show-password placeholder="再输入一次" />
            </el-form-item>
          </div>

          <div class="section-title">创作者资质</div>
          <div class="form-grid">
            <el-form-item label="真实姓名" prop="realName">
              <el-input v-model="form.realName" size="large" maxlength="20" placeholder="用于身份核验" />
            </el-form-item>
            <el-form-item label="联系电话" prop="phone">
              <el-input v-model="form.phone" size="large" maxlength="11" placeholder="11 位手机号" />
            </el-form-item>
          </div>
          <el-form-item label="创作经历（选填）">
            <el-input
              v-model="form.intro"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              placeholder="简单介绍你的探店经历、擅长菜系、更新频率等"
            />
          </el-form-item>
          <el-form-item label="作品链接（选填）">
            <el-input
              v-model="form.works"
              type="textarea"
              :autosize="{ minRows: 2 }"
              resize="none"
              maxlength="500"
              placeholder="主页、相册或过往作品链接，每行一个"
              @keydown="guardEnter"
            />
          </el-form-item>

          <el-button type="primary" size="large" style="width: 100%; margin-top: 6px" :loading="loading" @click="submit">
            注册并提交审核
          </el-button>
        </el-form>
        <div class="auth-switch">
          已有账号？<router-link to="/login">直接登录</router-link>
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
  font-size: clamp(28px, 3.8vw, 42px);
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
  width: min(480px, 100%);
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
  margin: 0 0 20px;
  font-size: 15px;
}

.section-title {
  margin: 10px 0 14px;
  padding-top: 16px;
  border-top: 1px dashed var(--line);
  font-size: 15px;
  font-weight: 600;
  color: var(--brand);
}

.auth-switch {
  margin-top: 18px;
  font-size: 15px;
  color: var(--muted);
  text-align: center;
}

.auth-switch a {
  color: var(--brand);
  font-weight: 600;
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
