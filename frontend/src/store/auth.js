import { defineStore } from 'pinia'
import { login as apiLogin, getMe } from '../api'

function loadUser() {
  try {
    return JSON.parse(localStorage.getItem('cm_user') || 'null')
  } catch (e) {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('cm_token') || '',
    user: loadUser()
  }),
  getters: {
    isLoggedIn: (s) => !!s.token,
    role: (s) => s.user?.role || '',
    name: (s) => s.user?.name || s.user?.username || '',
    isAdmin: (s) => s.user?.role === 'admin',
    canManage: (s) => ['admin', 'cadre'].includes(s.user?.role),
    canOrganize: (s) => ['admin', 'cadre', 'teacher'].includes(s.user?.role)
  },
  actions: {
    async login(payload) {
      const data = await apiLogin(payload)
      this.token = data.token
      this.user = data.user
      localStorage.setItem('cm_token', data.token)
      localStorage.setItem('cm_user', JSON.stringify(data.user))
      return data
    },
    async refreshUser() {
      const user = await getMe()
      this.user = user
      localStorage.setItem('cm_user', JSON.stringify(user))
      return user
    },
    setUser(user) {
      this.user = user
      localStorage.setItem('cm_user', JSON.stringify(user))
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('cm_token')
      localStorage.removeItem('cm_user')
    }
  }
})
