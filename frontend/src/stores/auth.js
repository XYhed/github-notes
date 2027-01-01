import { defineStore } from 'pinia'
import { authApi, userApi } from '@/api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('fe_token') || '',
    user: JSON.parse(localStorage.getItem('fe_user') || 'null'),
    roleNotice: null
  }),
  getters: {
    isLogin: (state) => Boolean(state.token),
    isAdmin: (state) => state.user?.role === 'ADMIN',
    // 只有审核通过的探店创作者（及管理员）可以发布探店内容
    canCreateNote: (state) => ['CREATOR', 'ADMIN'].includes(state.user?.role)
  },
  actions: {
    persist() {
      if (this.token) {
        localStorage.setItem('fe_token', this.token)
      } else {
        localStorage.removeItem('fe_token')
      }
      if (this.user) {
        localStorage.setItem('fe_user', JSON.stringify(this.user))
      } else {
        localStorage.removeItem('fe_user')
      }
    },
    async login(payload) {
      const data = await authApi.login(payload)
      this.token = data.token
      this.user = data.user
      this.persist()
      return data
    },
    async register(payload) {
      const data = await authApi.register(payload)
      this.token = data.token
      this.user = data.user
      this.persist()
      return data.user
    },
    async registerCreator(payload) {
      const data = await authApi.registerCreator(payload)
      this.token = data.token
      this.user = data.user
      this.persist()
      return data.user
    },
    async fetchMe() {
      if (!this.token) return null
      const user = await userApi.me()
      this.user = user
      this.persist()
      return user
    },
    logout() {
      this.token = ''
      this.user = null
      this.persist()
    }
  }
})
