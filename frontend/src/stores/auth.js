// 登录状态 store：token 和用户名存 localStorage，刷新不丢失。
import { defineStore } from 'pinia'
import { login as loginApi, fetchMe } from '@/api/auth'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    username: localStorage.getItem('username') || ''
  }),
  getters: {
    isLoggedIn: (state) => !!state.token
  },
  actions: {
    // 登录并保存 token。
    async login(username, password) {
      const data = await loginApi(username, password)
      this.token = data.token
      this.username = data.username
      localStorage.setItem('token', data.token)
      localStorage.setItem('username', data.username)
    },
    // 校验 token 并刷新用户名（失败由拦截器处理跳登录）。
    async fetchMe() {
      const data = await fetchMe()
      this.username = data.username
      localStorage.setItem('username', data.username)
    },
    // 退出登录，清除本地状态。
    logout() {
      this.token = ''
      this.username = ''
      localStorage.removeItem('token')
      localStorage.removeItem('username')
    }
  }
})
