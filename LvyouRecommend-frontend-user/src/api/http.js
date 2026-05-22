import axios from 'axios'
import { ElMessageBox } from 'element-plus'
import { useUserStore } from '../store/user'

const API_BASE = import.meta.env.VITE_API_BASE ?? '/api'

export const api = axios.create({
  baseURL: API_BASE,
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' }
})

let isRefreshing = false
let pendingQueue = []
let hasShownExpiredDialog = false

function isAuthEndpoint(url = '') {
  return /\/auth\/(login|register|refresh)/.test(url)
}

function showTokenExpiredDialog() {
  if (hasShownExpiredDialog) return
  hasShownExpiredDialog = true
  ElMessageBox.confirm(
    '您的登录已过期，请重新登录',
    '登录过期',
    {
      confirmButtonText: '重新登录',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    window.location.hash = '#/login'
    window.location.reload()
  }).catch(() => {
    // 用户取消，不做处理
  }).finally(() => {
    hasShownExpiredDialog = false
  })
}

api.interceptors.request.use((config) => {
  const user = useUserStore()
  if (user?.accessToken && !isAuthEndpoint(config?.url || '')) {
    config.headers.Authorization = `Bearer ${user.accessToken}`
  }
  return config
})

api.interceptors.response.use(
  (res) => res,
  async (error) => {
    const { response, config } = error || {}
    const originalRequest = config
    if (isAuthEndpoint(originalRequest?.url || '')) {
      return Promise.reject(error)
    }
    if (response && response.status === 401 && !originalRequest.__isRetry) {
      originalRequest.__isRetry = true
      const user = useUserStore()
      if (!user?.refreshToken) {
        user?.logout?.()
        showTokenExpiredDialog()
        return Promise.reject(error)
      }
      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          pendingQueue.push({ resolve, reject })
        }).then((token) => {
          originalRequest.headers.Authorization = `Bearer ${token}`
          return api(originalRequest)
        })
      }
      isRefreshing = true
      try {
        const resp = await api.post('/auth/refresh')
        const { access_token, refresh_token, user: userInfo } = resp.data || {}
        user.setTokens(access_token, refresh_token)
        if (userInfo) user.setProfile(userInfo)
        pendingQueue.forEach(p => p.resolve(access_token))
        pendingQueue = []
        originalRequest.headers.Authorization = `Bearer ${access_token}`
        return api(originalRequest)
      } catch (e) {
        pendingQueue.forEach(p => p.reject(e))
        pendingQueue = []
        user.logout()
        showTokenExpiredDialog()
        return Promise.reject(e)
      } finally {
        isRefreshing = false
      }
    }
    return Promise.reject(error)
  }
)

export function assetUrl(path) {
  const base = import.meta.env.VITE_ASSET_BASE ?? ''
  const raw = String(path || '').trim()
  if (!raw) return ''
  if (/^https?:\/\//i.test(raw)) return raw
  // Skip invalid placeholders like "item-xxxx" to avoid repeated 404s.
  const isLikelyFilePath = raw.startsWith('/')
    || raw.startsWith('static/')
    || raw.startsWith('uploads/')
    || raw.includes('/')
    || /\.[a-z0-9]{2,6}($|\?)/i.test(raw)
  if (!isLikelyFilePath) return ''
  return `${base}${raw.startsWith('/') ? '' : '/'}${raw}`
}

