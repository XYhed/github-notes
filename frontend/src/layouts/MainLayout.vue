<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { warn } from '@/utils/message'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const navs = [
  { name: 'home', label: '首页' },
  { name: 'shops', label: '找店铺' },
  { name: 'notes', label: '探店笔记' }
]

const province = ref('重庆')
// 目前只开通重庆业务，其余省份仅作展示（全部置灰），避免被误解为可选择
const closedProvinces = [
  '北京市', '天津市', '河北省', '山西省', '内蒙古自治区', '辽宁省', '吉林省', '黑龙江省',
  '上海市', '江苏省', '浙江省', '安徽省', '福建省', '江西省', '山东省', '河南省',
  '湖北省', '湖南省', '广东省', '广西壮族自治区', '海南省', '四川省', '贵州省', '云南省',
  '西藏自治区', '陕西省', '甘肃省', '青海省', '宁夏回族自治区', '新疆维吾尔自治区',
  '香港特别行政区', '澳门特别行政区', '台湾省'
]

function pickProvince(value) {
  if (value === '重庆') return
  warn('该地区暂未开放，当前仅支持重庆')
  province.value = '重庆'
}

const activeNav = computed(() => {
  if (route.name === 'home') return 'home'
  // 发布/编辑笔记属于独立创作页，导航栏不显示选中态
  if (route.name === 'note-create' || route.name === 'note-edit') return ''
  if (String(route.name).startsWith('shop')) return 'shops'
  if (String(route.name).startsWith('note')) return 'notes'
  return ''
})

function logout() {
  auth.logout()
  router.push('/')
}

</script>

<template>
  <div class="layout" :class="{ 'no-footer': route.meta.hideFooter }">
    <header class="site-header">
      <div class="container header-inner">
        <router-link to="/" class="brand">
          <span class="brand-mark">探</span>
          <span class="brand-text">
            <strong class="display">食迹</strong>
            <small>FOODIE TRAIL · 本地探店</small>
          </span>
        </router-link>

        <el-select
          v-model="province"
          class="region-select"
          size="small"
          title="当前仅开通重庆业务"
          @change="pickProvince"
        >
          <template #prefix><el-icon><Location /></el-icon></template>
          <el-option label="重庆市" value="重庆" />
          <el-option
            v-for="item in closedProvinces"
            :key="item"
            :label="`${item}（暂未开放）`"
            :value="item"
            disabled
          />
        </el-select>

        <nav class="navs">
          <router-link
            v-for="item in navs"
            :key="item.name"
            :to="{ name: item.name }"
            class="nav-link"
            :class="{ active: activeNav === item.name }"
          >
            {{ item.label }}
          </router-link>
        </nav>

        <div class="header-right">
          <template v-if="auth.isLogin">
            <el-button
              v-if="auth.canCreateNote"
              class="publish-btn"
              type="primary"
              round
              @click="router.push('/notes/new')"
            >
              <el-icon><EditPen /></el-icon> <span class="publish-text">发布探店</span>
            </el-button>
            <el-button v-else class="apply-btn" round plain @click="router.push('/creator')">
              <el-icon><EditPen /></el-icon> <span class="publish-text">申请创作者</span>
            </el-button>
            <router-link to="/me" class="user-chip" title="进入个人中心">
              <img :src="auth.user?.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
              <span>{{ auth.user?.nickname || auth.user?.username }}</span>
            </router-link>
            <el-button class="logout-btn" round plain @click="logout">
              <span class="logout-text">退出登录</span>
            </el-button>
          </template>
          <template v-else>
            <el-button type="primary" round class="login-btn" @click="router.push('/login')">登录</el-button>
            <el-button type="primary" round plain @click="router.push('/register')">注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="site-main">
      <router-view v-slot="{ Component }">
        <component :is="Component" />
      </router-view>
    </main>

    <footer v-if="!route.meta.hideFooter" class="site-footer">
      <div class="container footer-inner">
        <div class="footer-brand">
          <div class="brand">
            <span class="brand-mark">探</span>
            <span class="brand-text">
              <strong class="display">食迹</strong>
              <small>FOODIE TRAIL</small>
            </span>
          </div>
          <p>记录一座城市的味道，让每一家用心的小店都被看见。</p>
        </div>
        <div class="footer-links">
          <h4>发现</h4>
          <router-link to="/shops">本地店铺</router-link>
          <router-link to="/notes">探店笔记</router-link>
          <router-link to="/search">美食检索</router-link>
        </div>
        <div class="footer-links">
          <h4>参与</h4>
          <router-link to="/register">游客注册</router-link>
          <router-link to="/register/creator">创作者入驻</router-link>
          <router-link to="/creator">创作者认证</router-link>
          <router-link to="/notes/new">发布探店</router-link>
        </div>
        <div class="footer-links">
          <h4>关于</h4>
          <span>毕业设计作品</span>
          <span>Spring Boot + Vue</span>
          <span>© 2026 食迹</span>
        </div>
      </div>
    </footer>
  </div>
</template>

<style scoped>
.site-header {
  position: sticky;
  top: 0;
  z-index: 50;
  background: rgba(253, 247, 240, 0.97);
  border-bottom: 1px solid var(--line);
}

.header-inner {
  display: flex;
  align-items: center;
  gap: 18px;
  height: 68px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  flex: none;
}

.region-select {
  flex: none;
  width: 96px;
}

.region-select :deep(.el-select__wrapper) {
  height: 30px;
  padding: 0 6px;
  border-radius: 999px;
  background: #fff;
  box-shadow: 0 0 0 1px var(--line) inset;
}

.region-select :deep(.el-select__placeholder) {
  font-size: 13px;
  color: var(--ink-2);
}

.header-right :deep(.logout-btn) {
  height: 32px;
  padding: 0 12px;
  font-size: 13px;
}

.brand-mark {
  display: grid;
  place-items: center;
  width: 42px;
  height: 42px;
  border-radius: 13px;
  background: var(--brand);
  color: #fff;
  font-family: 'Songti SC', serif;
  font-size: 22px;
  font-weight: 700;
  box-shadow: 0 8px 18px -8px rgba(226, 85, 47, 0.8);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.brand-text strong {
  font-size: 22px;
  letter-spacing: 2.5px;
}

.brand-text small {
  color: var(--muted);
  font-size: 10px;
  letter-spacing: 1.2px;
}

.navs {
  display: flex;
  gap: 8px;
  flex: none;
}

.nav-link {
  padding: 8px 16px;
  border-radius: 999px;
  color: var(--ink-2);
  font-size: 16px;
  transition: all 0.2s;
}

.nav-link:hover {
  color: var(--brand);
}

.nav-link.active {
  background: #fff;
  color: var(--brand);
  box-shadow: 0 6px 16px -10px rgba(90, 48, 24, 0.5);
}

.header-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-right :deep(.el-button) {
  height: 36px;
  padding: 0 16px;
  font-size: 14px;
}

/* 未登录时把“登录”做成醒目的实心按钮，避免被当成普通文字链接 */
.header-right :deep(.login-btn) {
  min-width: 88px;
  font-weight: 600;
  letter-spacing: 1px;
  box-shadow: 0 10px 20px -12px rgba(226, 85, 47, 0.95);
}

/* 发布探店：橙色系的轻微上浮与按压反馈，避免点击时闪成默认蓝 */
.header-right :deep(.apply-btn) {
  color: var(--brand);
  border-color: #f0c8b8;
  background: #fff6f1;
}

.header-right :deep(.apply-btn:hover) {
  color: #fff;
  border-color: var(--brand);
  background: var(--brand);
}

.header-right :deep(.publish-btn) {
  --el-button-hover-bg-color: #d9491f;
  --el-button-hover-border-color: #d9491f;
  --el-button-active-bg-color: #b93a1a;
  --el-button-active-border-color: #b93a1a;
  transition: background-color 0.22s ease, box-shadow 0.22s ease,
    transform 0.2s cubic-bezier(0.34, 1.56, 0.64, 1);
  will-change: transform;
}

.header-right :deep(.publish-btn:hover) {
  transform: translateY(-1.5px);
  box-shadow: 0 12px 22px -14px rgba(226, 85, 47, 0.95);
}

.header-right :deep(.publish-btn:active) {
  transform: translateY(0) scale(0.95);
  box-shadow: none;
  transition-duration: 0.08s;
}

.header-right :deep(.publish-btn .el-icon) {
  transition: transform 0.2s ease;
}

.header-right :deep(.publish-btn:hover .el-icon) {
  transform: rotate(-10deg) scale(1.08);
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 36px;
  padding: 0 12px 0 4px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid var(--line);
  cursor: pointer;
  font-size: 13px;
  color: var(--ink-2);
  transition: border-color 0.2s, box-shadow 0.2s;
}

.user-chip:hover {
  border-color: rgba(226, 85, 47, 0.45);
  color: var(--brand);
  box-shadow: 0 6px 16px -12px rgba(90, 48, 24, 0.9);
}

.user-chip img {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
}

.layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.site-main {
  display: flex;
  flex-direction: column;
  flex: 1 0 auto;
  /* 预留首屏高度，避免列表异步加载完成时页脚上移造成闪烁 */
  min-height: calc(100vh - 68px);
}

.site-footer {
  flex: 0 0 auto;
  margin-top: 26px;
  background: #241a14;
  color: rgba(255, 255, 255, 0.72);
}

.no-footer :deep(.page) {
  margin-block: 0;
  padding-bottom: 26px;
}

.footer-inner {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr 1fr;
  gap: 28px;
  padding: 44px 0;
}

.footer-brand .brand-mark {
  background: var(--brand);
}

.footer-brand .brand-text strong {
  color: #fff;
}

.footer-brand .brand-text small {
  color: rgba(255, 255, 255, 0.5);
}

.footer-brand p {
  margin: 16px 0 0;
  font-size: 13px;
  line-height: 1.8;
  max-width: 300px;
}

.footer-links {
  display: flex;
  flex-direction: column;
  gap: 10px;
  font-size: 13px;
}

.footer-links h4 {
  margin: 0 0 6px;
  color: #fff;
  font-size: 14px;
}

.footer-links a:hover {
  color: var(--brand);
}

@media (max-width: 1240px) {
  .brand-text small {
    display: none;
  }
}

@media (max-width: 1120px) {
  .brand-text {
    display: none;
  }
  .header-inner {
    gap: 14px;
  }
}

/* 125% 缩放（约 1152px）时先收紧间距，避免“发布探店”把导航挤没 */
@media (max-width: 1180px) {
  .header-inner {
    gap: 10px;
  }
  .navs {
    gap: 2px;
  }
  .nav-link {
    padding: 8px 11px;
    font-size: 15px;
  }
  .header-right {
    gap: 6px;
  }
  .region-select {
    width: 92px;
  }
}

@media (max-width: 1040px) {
  .nav-link {
    padding: 8px 12px;
    font-size: 15px;
  }
  .header-right :deep(.el-button) {
    padding: 0 12px;
  }
  .user-chip {
    padding: 0 6px 0 4px;
  }
  .user-chip span {
    display: none;
  }
}

/* 窄屏（含 150% 浏览器缩放）：导航换到第二行，保证首页/找店铺/探店笔记始终可见 */
@media (max-width: 960px) {
  .header-inner {
    flex-wrap: wrap;
    height: auto;
    padding: 10px 0;
    row-gap: 8px;
  }
  .navs {
    order: 3;
    width: 100%;
    justify-content: center;
  }
  .footer-inner {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 760px) {
  .publish-text {
    display: none;
  }
  .header-right :deep(.el-button) {
    padding: 0 10px;
  }
  .logout-btn {
    font-size: 13px;
  }
}

@media (max-width: 640px) {
  .brand small {
    display: none;
  }

  .user-chip span {
    display: none;
  }

  .user-chip {
    padding: 3px;
  }

  .publish-btn {
    padding: 0 12px;
  }

  .footer-inner {
    grid-template-columns: 1fr;
  }
}
</style>
