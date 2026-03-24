import { defineStore } from 'pinia'
import { authApi } from '@/api'
import type { User } from '@/types'

export const useUserStore = defineStore('user', {
  state: () => ({
    user: null as User | null,
    token: localStorage.getItem('token') || '',
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    username: (state) => state.user?.username || '',
    role: (state) => state.user?.role || '',
  },

  actions: {
    async login(username: string, password: string) {
      try {
        const res = await authApi.login({ username, password })
        this.token = res.token
        this.user = res.user
        localStorage.setItem('token', res.token)
        return true
      } catch (error) {
        console.error('Login failed:', error)
        return false
      }
    },

    async logout() {
      try {
        await authApi.logout()
      } catch (error) {
        console.error('Logout failed:', error)
      } finally {
        this.token = ''
        this.user = null
        localStorage.removeItem('token')
      }
    },

    async fetchUser() {
      if (!this.token) return
      try {
        const user = await authApi.getCurrentUser()
        this.user = user
      } catch (error) {
        console.error('Fetch user failed:', error)
        this.logout()
      }
    },
  },
})
