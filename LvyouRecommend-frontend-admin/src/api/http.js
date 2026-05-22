import axios from 'axios'
import { ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE,
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' }
})

let isRefreshing = false
let requestQueue = []
let hasShownExpiredDialog = false

function processQueue(error, token = null) {
  requestQueue.forEach(p => {
    if (error) {
      p.reject(error)
    } else {
      p.resolve(token)
    }
  })
  requestQueue = []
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
  const auth = useAuthStore()
  if (auth.token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${auth.token}`
  }
  return config
})

api.interceptors.response.use(
  (res) => res,
  async (error) => {
    const original = error.config
    if (!original || original._retry) {
      return Promise.reject(error)
    }
    const status = error?.response?.status
    if (status === 401) {
      const auth = useAuthStore()
      if (!auth.refreshToken) {
        showTokenExpiredDialog()
        return Promise.reject(error)
      }

      if (isRefreshing) {
        return new Promise((resolve, reject) => {
          requestQueue.push({ resolve, reject })
        }).then((token) => {
          original.headers.Authorization = `Bearer ${token}`
          original._retry = true
          return api(original)
        })
      }

      isRefreshing = true
      try {
        const data = await auth.refresh()
        processQueue(null, data.access_token)
        original.headers.Authorization = `Bearer ${data.access_token}`
        original._retry = true
        return api(original)
      } catch (e) {
        processQueue(e, null)
        await auth.logout()
        showTokenExpiredDialog()
        return Promise.reject(e)
      } finally {
        isRefreshing = false
      }
    }
    return Promise.reject(error)
  }
)

export function buildQuery(obj = {}) {
  const params = new URLSearchParams()
  Object.entries(obj).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') params.set(k, v)
  })
  return params.toString()
}

