import { defineStore } from 'pinia'
import axios from 'axios'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    refreshToken: localStorage.getItem('refresh_token') || '',
    user: JSON.parse(localStorage.getItem('user') || 'null')
  }),
  actions: {
    async login({ username, password }) {
      const res = await axios.post(`${import.meta.env.VITE_API_BASE.replace(/\/$/, '')}/auth/login`, {
        username,
        password
      })
      const data = res.data
      this.token = data.access_token
      this.refreshToken = data.refresh_token
      this.user = data.user
      localStorage.setItem('token', this.token)
      localStorage.setItem('refresh_token', this.refreshToken)
      localStorage.setItem('user', JSON.stringify(this.user))
      return data
    },
    async logout() {
      this.token = ''
      this.refreshToken = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('refresh_token')
      localStorage.removeItem('user')
    },
    async refresh() {
      if (!this.refreshToken) throw new Error('No refresh token')
      const res = await axios.post(`${import.meta.env.VITE_API_BASE.replace(/\/$/, '')}/auth/refresh`, null, {
        headers: {
          Authorization: `Bearer ${this.refreshToken}`
        }
      })
      const data = res.data
      this.token = data.access_token
      this.refreshToken = data.refresh_token || this.refreshToken
      if (data.user) this.user = data.user
      localStorage.setItem('token', this.token)
      if (data.refresh_token) localStorage.setItem('refresh_token', this.refreshToken)
      if (data.user) localStorage.setItem('user', JSON.stringify(this.user))
      return data
    }
  }
})
