import { defineStore } from 'pinia'
import type { User } from '@/types'

export const useUserStore = defineStore('user', {
  state: () => ({
    user: {
      id: '1',
      username: 'admin',
      role: 'admin',
      token: 'default-token',
    } as User,
    token: localStorage.getItem('token') || 'default-token',
  }),

  getters: {
    isLoggedIn: () => true, // 暂时跳过登录验证
    username: (state) => state.user?.username || 'admin',
    role: (state) => state.user?.role || 'admin',
  },

  actions: {
    async login(username: string, _password: string) {
      // 暂时直接返回成功
      this.token = 'default-token'
      this.user = {
        id: '1',
        username: username,
        role: 'admin',
        token: 'default-token',
      }
      localStorage.setItem('token', 'default-token')
      return true
    },

    async logout() {
      // 暂时禁用登出功能,保持登录状态
      // this.token = ''
      // this.user = null
      // localStorage.removeItem('token')
    },

    async fetchUser() {
      // 暂时不做任何操作
      this.user = {
        id: '1',
        username: 'admin',
        role: 'admin',
        token: 'default-token',
      }
    },
  },
})
