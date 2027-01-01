<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { noteApi, userApi } from '@/api'
import NoteCard from '@/components/NoteCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import RoleTag from '@/components/RoleTag.vue'

const route = useRoute()
const user = ref(null)
const notes = ref([])
const total = ref(0)
const loading = ref(true)

onMounted(async () => {
  try {
    const [detail, noteData] = await Promise.all([
      userApi.detail(route.params.id),
      noteApi.page({ userId: route.params.id, page: 1, size: 24, sort: 'latest' })
    ])
    user.value = detail
    notes.value = noteData.records
    total.value = noteData.total
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="container" v-if="user">
      <div class="user-head">
        <img :src="user.avatar || '/images/avatars/avatar-1.jpg'" alt="avatar" />
        <div>
          <div class="name-row">
            <h1 class="display">{{ user.nickname }}</h1>
          <RoleTag :role="user.role" />
          </div>
          <p class="muted">{{ user.bio || '这个人很爱吃，还没写简介。' }}</p>
          <div class="stats">
            <span><strong>{{ user.noteCount }}</strong> 篇探店笔记</span>
            <span>加入于 {{ (user.createTime || '').slice(0, 10) }}</span>
          </div>
        </div>
      </div>

      <div class="section-head">
        <div>
          <h2 class="display">TA 的探店笔记</h2>
          <div class="sub">Published Stories</div>
        </div>
      </div>
      <div v-if="notes.length" class="note-grid">
        <NoteCard v-for="note in notes" :key="note.id" :note="note" />
      </div>
      <EmptyState
        v-else
        icon="Notebook"
        title="还没有公开的探店笔记"
        description="等 TA 记录下第一顿值得分享的饭。"
      />
    </div>
  </div>
</template>

<style scoped>
.user-head {
  display: flex;
  align-items: center;
  gap: 22px;
  padding: 24px 0 8px;
}

.user-head > img {
  width: 88px;
  height: 88px;
  border-radius: 50%;
  object-fit: cover;
  border: 4px solid #fff;
  box-shadow: var(--shadow);
}

.name-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.name-row h1 {
  margin: 0;
  font-size: 28px;
}

.user-head p {
  margin: 10px 0 12px;
}

.stats {
  display: flex;
  gap: 24px;
  font-size: 15px;
  color: var(--muted);
}

.stats strong {
  color: var(--ink);
  font-size: 18px;
}

.tag.role-creator {
  background: linear-gradient(135deg, #fff8e8, #ffedc9);
  border: 1px solid rgba(196, 146, 52, 0.42);
  color: #92600a;
}

.tag.role-creator .seal {
  color: #b07c1d;
}

.tag.role-user {
  background: rgba(226, 85, 47, 0.08);
  border: 1px solid rgba(226, 85, 47, 0.18);
  color: #b8532f;
}

.tag.role-admin {
  background: #2b1d14;
  border: 1px solid #3d2a1d;
  color: #f3e2c7;
}
</style>
