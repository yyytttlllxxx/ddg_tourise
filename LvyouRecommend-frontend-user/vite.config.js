import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const backendTarget = env.VITE_PROXY_TARGET || 'http://127.0.0.1:8000'
  return {
    base: './', // 使用相对路径
    plugins: [vue()],
    server: {
      host: true,
      port: 8001,
      strictPort: true,
      // Improve HMR reliability on WSL/VMs/network filesystems
      watch: {
        usePolling: true,
        interval: 100
      },
      // Ensure HMR connects correctly when accessed via localhost
      hmr: {
        protocol: 'ws',
        host: '127.0.0.1',
        clientPort: 8001
      },
      proxy: {
        '/api': {
          target: backendTarget,
          changeOrigin: true
        },
        '/static': {
          target: backendTarget,
          changeOrigin: true
        }
      }
    },
    define: {
      __APP_TITLE__: JSON.stringify(env.VITE_APP_TITLE || '旅游规划系统')
    },
    css: {
      preprocessorOptions: {
        scss: {
          additionalData: `@use "./src/styles/variables.scss" as *;`
        }
      }
    }
  }
})
