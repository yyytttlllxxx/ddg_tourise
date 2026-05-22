import axios from 'axios'
import { api } from '@/api/http'

const BASE = ''

export const authApi = {
  login(payload) {
    return axios.post(`${import.meta.env.VITE_API_BASE.replace(/\/$/, '')}/auth/login`, payload)
  },
  logout() {
    return api.post(`${BASE}/auth/logout`)
  },
  refreshWithRefreshToken(refreshToken) {
    return axios.post(`${import.meta.env.VITE_API_BASE.replace(/\/$/, '')}/auth/refresh`, null, {
      headers: { Authorization: `Bearer ${refreshToken}` }
    })
  }
}

