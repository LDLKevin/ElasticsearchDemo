import { defineStore } from 'pinia'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('dms_token') || '',
    userId: localStorage.getItem('dms_user') || ''
  }),
  actions: {
    setAuth(token, userId) {
      this.token = token
      this.userId = userId
      localStorage.setItem('dms_token', token)
      localStorage.setItem('dms_user', userId)
    },
    clear() {
      this.token = ''
      this.userId = ''
      localStorage.removeItem('dms_token')
      localStorage.removeItem('dms_user')
    }
  }
})
