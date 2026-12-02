import { defineStore } from 'pinia'
import type { UserInfo } from '@/types'
import * as authApi from '@/api/auth'
import { getUnreadSummary } from '@/api/message'
import { TOKEN_KEY, USER_KEY } from '@/api/request'

function readUser(): UserInfo | null {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    userInfo: readUser() as UserInfo | null,
    unreadNotifications: 0,
    unreadMessages: 0,
    unreadTotal: 0
  }),
  getters: {
    isLogin: (state) => !!state.token,
    isAdmin: (state) => !!state.userInfo?.admin,
    isSuperAdmin: (state) => !!state.userInfo?.superAdmin || state.userInfo?.role === 'super_admin',
    displayName: (state) => state.userInfo?.nickname || state.userInfo?.username || ''
  },
  actions: {
    setToken(token: string) {
      this.token = token
      localStorage.setItem(TOKEN_KEY, token)
    },
    setUser(user: UserInfo | null) {
      this.userInfo = user
      if (user) localStorage.setItem(USER_KEY, JSON.stringify(user))
      else localStorage.removeItem(USER_KEY)
    },
    async login(payload: { username: string; password: string }) {
      const token = await authApi.login(payload)
      this.setToken(token)
      await this.fetchMe()
      await this.fetchUnread()
    },
    async fetchMe() {
      const user = await authApi.getMe()
      this.setUser(user)
      return user
    },
    async fetchUnread() {
      if (!this.token) {
        this.unreadNotifications = 0
        this.unreadMessages = 0
        this.unreadTotal = 0
        return
      }
      try {
        const data = await getUnreadSummary()
        this.unreadNotifications = data.notifications || 0
        this.unreadMessages = data.messages || 0
        this.unreadTotal = data.total || 0
      } catch {
        // 忽略网络或未登录状态瞬时异常
      }
    },
    async logout() {
      try {
        await authApi.logout()
      } catch {
        // 忽略退出接口异常，前端仍然清理登录态
      }
      this.clear()
    },
    clear() {
      this.token = ''
      this.userInfo = null
      this.unreadNotifications = 0
      this.unreadMessages = 0
      this.unreadTotal = 0
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    }
  }
})