import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

// https://vitejs.dev/config/
export default defineConfig({
  base: './', // 使用相对路径
  plugins: [vue()],
  server: {
    port: 8002,
    host: true,
    strictPort: true,
    // Improve file change detection in WSL/network filesystems.
    watch: {
      usePolling: true,
      interval: 100
    },
    // Force HMR websocket to reconnect to the dev server port.
    hmr: {
      protocol: 'ws',
      host: '127.0.0.1',
      clientPort: 8002
    },
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8000',
        changeOrigin: true
      },
      '/static': {
        target: 'http://127.0.0.1:8000',
        changeOrigin: true
      }
    }
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  }
})
